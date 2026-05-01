# AI Code Hub 模块三意图检索实现总结

## 1. 目标定位

模块三不是普通的关键词查询页面，而是平台“代码资产可复用”的核心入口。结合产品原型和 `module3-search-api.md`，当前实现目标是：用户不需要记住类名或方法名，只要输入自然语言需求、技术关键词或筛选条件，就能从模块二沉淀并索引好的代码资产中找到可复用代码片段。

当前阶段完成的是 Elasticsearch + MySQL 的真实检索闭环：

1. 前端提交自然语言 query、语言、部门和标签筛选条件。
2. 后端记录搜索词统计和用户搜索历史。
3. 后端使用 Elasticsearch 对资产名、摘要、标签、类名、方法名、代码片段和聚合文本做检索。
4. 后端根据 ES 命中的 assetId 回查 MySQL，补齐资产摘要、复用次数、结构树和注意事项。
5. 前端展示真实搜索结果和错误，不使用 mock 数据兜底。
6. 用户点击搜索结果后，前端调用点击接口，后端写入点击记录。
7. 搜索页会读取并展示当前用户最近搜索历史，顶部搜索框也会跳转并复用同一搜索接口。
8. 搜索结果详情区支持点赞与显式“标记复用”，并且二者都支持再次点击取消，真实写入现有反馈统计表。
9. 搜索词统计除写入 MySQL 外，还会进入 Redis 热搜实时榜，供工作台与看板优先读取。

这样可以让模块二的资产摄入结果被模块三真实消费，也为后续 pgvector 语义召回、ES/向量合并重排和数据反馈看板打基础。

## 2. 技术栈

### 后端

- Java 11
- Spring Boot 2.6.13
- Spring MVC
- MyBatis
- MySQL：保存资产元数据、结构树、注意事项、搜索历史、点击记录和统计数据
- Elasticsearch 8 Java Client：执行资产全文、符号和标签检索
- JWT：搜索接口认证

### 前端

- Next.js App Router
- React
- Server Actions
- Tailwind CSS
- JWT Cookie 登录态

## 3. 核心接口

### 混合检索

```http
POST /api/v1/search/hybrid
Authorization: Bearer <token>
```

请求体：

```json
{
  "query": "有没有能同时支持符号检索和语义检索的代码？",
  "language": "Java",
  "department": "支付平台组",
  "tags": ["Spring Boot", "高复用"],
  "pageNum": 1,
  "pageSize": 10
}
```

返回：

```json
{
  "code": 0,
  "message": "success",
  "data": {
    "searchId": "SEARCH-20260426-8F3A2C10",
    "total": 1,
    "pageNum": 1,
    "pageSize": 10,
    "list": [
      {
        "id": "1024#chunk-1",
        "assetId": 1024,
        "title": "OrderRiskRuleEngine.java",
        "language": "Java",
        "department": "支付平台组",
        "trust": 92,
        "reuseCount": 38,
        "matchReason": ["排序：第 1 位真实检索结果", "方法：evaluateRisk"],
        "summary": "封装订单风控规则评估逻辑。",
        "code": "public RiskResult evaluateRisk(Order order) { ... }",
        "tree": ["OrderRiskRuleEngine", "  evaluateRisk"],
        "cautions": ["复用前请确认订单状态枚举是否一致。"]
      }
    ]
  }
}
```

### 记录搜索结果点击

```http
POST /api/v1/search/click
Authorization: Bearer <token>
```

请求体：

```json
{
  "searchId": "SEARCH-20260426-8F3A2C10",
  "query": "订单风控规则怎么复用",
  "assetId": 1024,
  "rankNo": 1
}
```

返回：

```json
{
  "code": 0,
  "message": "success",
  "data": null
}
```

## 4. 后端实现链路

涉及代码：

- `ai-code-hub-backend/src/main/java/com/example/aicodehubbackend/search/controller/SearchController.java`
- `ai-code-hub-backend/src/main/java/com/example/aicodehubbackend/search/service/impl/SearchServiceImpl.java`
- `ai-code-hub-backend/src/main/java/com/example/aicodehubbackend/search/mapper/SearchMapper.java`
- `ai-code-hub-backend/src/main/resources/mappers/SearchMapper.xml`

### 4.1 检索流程

```text
校验登录态和 query
  ↓
生成 searchId
  ↓
写入 search_query_stat 和 user_search_history
  ↓
调用 Elasticsearch multi_match
  ↓
应用 language / department / tags filter
  ↓
从 ES hit 中提取 assetId / chunkId / codeChunk / className / methodName / tags
  ↓
按 assetId 回查 MySQL 中 ONLINE 资产
  ↓
补齐 reuseCount / structure tree / cautions
  ↓
组装 SearchHybridResponse 返回前端
```

### 4.2 点击记录流程

```text
校验登录态、query、assetId
  ↓
规范化 rankNo
  ↓
写入 search_result_click
```

### 4.3 结果 ID 策略

搜索结果 `id` 优先使用：

```text
assetId + "#" + chunkId
```

如果 ES 文档没有 `chunkId`，则使用：

```text
assetId + "#" + rankNo
```

这样避免同一个资产多个代码片段命中时，前端列表 key 重复。

## 5. 前端实现链路

涉及代码：

- `ai_code_hub_front/src/app/search/page.tsx`
- `ai_code_hub_front/src/app/search/actions.ts`
- `ai_code_hub_front/src/lib/api/modules/search.ts`
- `ai_code_hub_front/src/types/index.ts`

前端行为：

1. 搜索框输入自然语言需求。
2. 筛选器将 Java、Spring Boot、支付平台组、高复用、近 90 天映射为 `language`、`department`、`tags`。
3. Server Action 调用 `POST /api/v1/search/hybrid`。
4. 成功时展示真实结果，并明确展示每条结果的 `assetId`。
5. 结果列表使用 `pageNum/pageSize` 分页，前端通过上一页/下一页翻页，不做无限下拉。
6. 选择结果后默认展示命中片段、结构树和注意事项。
7. 点击“查看完整源码”后，前端通过资产详情代理接口读取 `code_asset.code_content` 并展示完整源码。
8. 完整源码加载后支持“复制源码”和“下载源码”，下载走 `/api/v1/assets/{assetId}/source/download`。
9. 点击“送去智能适配”跳转 `/adapt?assetId={assetId}`，模块四再用完整源码执行适配。
10. 失败时展示真实错误，不回退到 mock 数据。
11. 点击搜索结果时调用 `POST /api/v1/search/click`。

## 6. 涉及数据表

### 搜索行为

- `search_query_stat`：累计搜索词和部门维度统计。
- `user_search_history`：记录当前登录用户的搜索历史。
- `search_result_click`：记录用户点击了哪个搜索结果。

### 搜索结果补齐

- `code_asset`：资产主表，只返回 `ONLINE` 资产。
- `asset_feedback_stat`：补齐复用次数。
- `code_asset_structure`：补齐结构树。
- `code_asset_caution`：补齐复用注意事项。
- `code_asset_tag`：模块二写入标签，ES 索引用于筛选和匹配原因。

## 7. Elasticsearch 检索字段

当前检索使用 multi_match：

- `searchText^3`
- `assetName^2`
- `summary^2`
- `codeChunk`
- `className^2`
- `methodName^2`
- `tags`

筛选字段：

- `language`
- `department`
- `tags`

建议 ES 索引名与配置保持一致：

```properties
app.elasticsearch.asset-index=ai_code_hub_assets
```

## 8. 当前边界

已完成：

- `/api/v1/search/hybrid`
- `/api/v1/search/click`
- JWT 登录态校验
- query 参数校验
- ES multi_match 检索
- language / department / tags filter
- MySQL 补齐资产信息、结构树、注意事项、复用次数
- 搜索词统计
- 用户搜索历史
- 搜索结果点击记录
- 前端真实接口调用
- 前端错误真实展示
- 前端不使用模块三 mock 搜索结果兜底

未做：

- pgvector 语义向量召回
- ES 召回与向量召回合并重排
- 搜索历史查询接口 `/api/v1/search/history`
- 热门搜索词接口 `/api/v1/search/hot-queries`
- Redis 热搜榜和高频缓存
- 举报/下线资产对排序策略的增强

## 9. 后续 pgvector 增强方向

模块二已经能把代码 chunk 元数据和可选 embedding 写入 pgvector。后续模块三可以继续增强：

1. 使用与模块二一致的 Embedding provider 将 query 转为向量。
2. 查询 `code_asset_embedding` 中的 chunk 向量相似度。
3. 与 ES 命中结果按 assetId/chunkId 去重。
4. 结合 ES 分数、向量相似度、复用次数、点击反馈和资产状态计算统一 trust。
5. 返回同一套 `SearchResult` 响应结构，前端无需改协议。

## 10. 联调验收清单

1. 已登录用户访问 `/search`。
2. 空 query 前端提示“请输入搜索需求”。
3. 后端未启动或 ES 不可用时，前端展示真实错误，不出现假数据。
4. 模块二上传并处理成功至少一个资产，资产状态为 `ONLINE`。
5. ES 中存在 `ai_code_hub_assets` 索引和对应资产文档。
6. 搜索资产名、摘要关键词、类名或方法名能返回真实结果。
7. Java、Spring Boot、支付平台组、高复用、近 90 天筛选能进入请求体。
8. 返回结果包含 `assetId`、`title`、`summary`、`code`、`tree`、`cautions`。
9. 同一资产多个 chunk 命中时，前端列表 key 不重复。
10. 点击搜索结果后，`search_result_click` 新增记录。
11. 搜索后，`search_query_stat` 和 `user_search_history` 新增或更新记录。
