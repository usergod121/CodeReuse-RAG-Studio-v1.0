# AI Code Hub - 模块3：意图检索接口文档

## 1. 模块说明

### 1.1 模块名称

意图检索引擎 Intent Search / Hybrid Code Search

### 1.2 模块定位

模块三负责把用户的自然语言需求、技术关键词、类名、方法名、标签和部门筛选转化为代码资产检索请求，返回最匹配的可复用代码片段、结构树、摘要和复用注意事项。

根据项目原型，检索模块的核心价值是：用户不需要记住具体类名或方法名，只要输入“订单风控规则怎么复用”这类口语化描述，系统就能从已沉淀的代码资产中找出最接近的代码。

模块三依赖模块二的资产入库结果：

1. 模块二上传并异步处理代码资产。
2. JavaParser 解析类、方法、结构树和代码 chunk。
3. LangChain4j 生成摘要、标签、注意事项。
4. Elasticsearch 保存全文、符号、标签、摘要等倒排索引。
5. pgvector 保存代码 chunk 的语义向量。
6. 模块三在搜索时执行符号/全文检索与语义向量检索，并合并重排结果。

当前前端和文档以产品原型为基准设计。后端已有一版初始实现时，必须以本文档和前端调用契约为准；若实现细节与本文档冲突，优先调整后端实现，避免前后端协议漂移。

---

## 2. 前端接入策略

### 2.1 当前前端页面

页面位置：

```text
E:\ai-code-hub\ai_code_hub_front\src\app\search\page.tsx
```

接口调用位置：

```text
E:\ai-code-hub\ai_code_hub_front\src\app\search\actions.ts
E:\ai-code-hub\ai_code_hub_front\src\lib\api\modules\search.ts
```

### 2.2 数据策略

模块三前端不再使用搜索 mock 数据兜底。

```text
前端只调用真实接口。
接口成功则渲染真实结果。
接口失败则展示真实错误。
接口未实现或后端未启动时，不允许回退到假数据冒充结果。
```

这样做是为了避免模块三联调时把 Elasticsearch、pgvector、MySQL、鉴权或索引缺失问题误判成搜索成功。

### 2.3 当前前端已约定的接口

搜索页当前调用：

1. `POST /api/v1/search/hybrid`
2. `POST /api/v1/search/click`

前端搜索请求会携带：

- `query`
- `language`
- `department`
- `tags`
- `pageNum`
- `pageSize`

筛选器当前支持多选选中态，检索时会把选中条件合入请求：

| 前端筛选项 | 请求字段 |
|---|---|
| Java | `language = "Java"` |
| 支付平台组 | `department = "支付平台组"` |
| Spring Boot | `tags` 包含 `Spring Boot` |
| 高复用 | `tags` 包含 `高复用` |
| 近 90 天 | `tags` 包含 `近 90 天` |

---

## 3. 通用规范

### 3.1 认证方式

模块三接口需要登录态，统一使用 JWT：

```http
Authorization: Bearer <token>
```

### 3.2 通用响应结构

非流式接口统一返回：

```json
{
  "code": 0,
  "message": "success",
  "data": {}
}
```

### 3.3 常见错误码

| code | message | 说明 |
|---:|---|---|
| 0 | success | 成功 |
| 400 | bad request | 参数错误，例如 query 为空 |
| 401 | unauthorized | 未登录或 token 失效 |
| 403 | forbidden | 无权限访问该资产 |
| 404 | not found | 资源不存在 |
| 500 | internal server error | 服务端异常 |

---

## 4. 接口总览

| 接口 | 方法 | 说明 | 前端是否已对接 | 当前阶段优先级 |
|---|---|---|---|---|
| `/api/v1/search/hybrid` | POST | 混合检索代码资产 | 是 | 必须 |
| `/api/v1/search/click` | POST | 记录搜索结果点击 | 是 | 必须 |
| `/api/v1/search/history` | GET | 查询当前用户搜索历史 | 是 | 建议 |
| `/api/v1/assets/{assetId}/vote` | POST | 点赞开关，再次点击可取消 | 是 | 建议 |
| `/api/v1/assets/{assetId}/reuse` | POST | 复用开关，再次点击可取消 | 是 | 建议 |
| `/api/v1/search/hot-queries` | GET | 查询热门搜索词 | 否 | 后续 |

---

## 5. 接口详情

## 5.1 混合检索

```http
POST /api/v1/search/hybrid
```

### 5.1.1 接口说明

用户输入自然语言需求后，调用该接口检索代码资产。

设计目标不是单纯 SQL like，而是产品原型里的“双路召回”：

1. 符号/全文召回：通过 Elasticsearch 检索资产名、摘要、标签、类名、方法名、代码 chunk。
2. 语义向量召回：通过 Embedding 模型把 query 转为向量，在 pgvector 中按相似度检索代码 chunk。
3. 合并重排：把 ES 结果和向量结果按分数、资产状态、复用次数、点击反馈等信息合并。
4. 补齐详情：从 MySQL 查询资产元数据、结构树、注意事项、复用次数。
5. 记录搜索行为：写入搜索历史和查询统计。
6. 同时更新 Redis `search:hot` 热搜榜，供工作台和看板优先读取。

当前阶段允许先完成 ES + MySQL 的真实检索闭环，但接口结构必须为后续 pgvector 语义召回预留，不允许再引入前端 mock 假数据兜底。

### 5.1.2 请求体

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

### 5.1.3 请求参数说明

| 字段 | 类型 | 必填 | 说明 |
|---|---|---:|---|
| query | string | 是 | 用户自然语言需求、关键词、类名、方法名或混合描述 |
| language | string | 否 | 语言筛选，如 Java、TypeScript、Go |
| department | string | 否 | 部门/团队筛选 |
| tags | string[] | 否 | 标签筛选，如 Spring Boot、高复用、近 90 天 |
| pageNum | integer | 否 | 页码，默认 1 |
| pageSize | integer | 否 | 每页数量，默认 10，建议最大 50 |

### 5.1.4 响应示例

```json
{
  "code": 0,
  "message": "success",
  "data": {
    "searchId": "SEARCH-20260426-8F3A2C10",
    "total": 2,
    "pageNum": 1,
    "pageSize": 10,
    "list": [
      {
        "id": "1024#OrderRiskRuleEngine#1",
        "assetId": 1024,
        "title": "OrderRiskRuleEngine.java",
        "language": "Java",
        "department": "支付平台组",
        "trust": 92,
        "reuseCount": 38,
        "matchReason": [
          "语义匹配：订单风控规则",
          "方法：evaluateRisk",
          "标签：Spring Boot、高复用"
        ],
        "summary": "封装订单风控规则评估逻辑，适合复用到支付前置校验场景。",
        "code": "public RiskResult evaluateRisk(Order order) { ... }",
        "tree": [
          "OrderRiskRuleEngine",
          "  evaluateRisk",
          "  buildRiskContext"
        ],
        "cautions": [
          "复用前请确认订单状态枚举是否一致。",
          "风控阈值建议放入当前项目配置中心。"
        ]
      }
    ]
  }
}
```

### 5.1.5 data 字段说明

| 字段 | 类型 | 说明 |
|---|---|---|
| searchId | string | 本次搜索 ID，用于点击记录和后续分析 |
| total | integer | 命中总数 |
| pageNum | integer | 当前页码 |
| pageSize | integer | 每页数量 |
| list | SearchResult[] | 搜索结果列表 |

### 5.1.6 SearchResult 字段说明

| 字段 | 类型 | 说明 |
|---|---|---|
| id | string | 前端列表 key，建议使用 chunkId 或 assetId + chunkId |
| assetId | number | 资产 ID，点击记录和后续智能适配会使用 |
| title | string | 资产标题，通常是资产名或文件名 |
| language | string | 代码语言 |
| department | string | 所属部门 |
| trust | number | 推荐可信度，0-100 |
| reuseCount | number | 复用次数 |
| matchReason | string[] | 匹配原因，用于解释为什么推荐该资产 |
| summary | string | 资产摘要 |
| code | string | 最相关代码片段 |
| tree | string[] | 结构树文本，前端按行展示 |
| cautions | string[] | 复用注意事项 |

### 5.1.7 后端实现建议

#### 第一阶段：ES + MySQL 真实检索

1. 校验登录态和 `query`。
2. 写入搜索统计和用户搜索历史。
3. 使用 Elasticsearch 对以下字段做 multi_match：
   - `searchText`
   - `assetName`
   - `summary`
   - `codeChunk`
   - `className`
   - `methodName`
   - `tags`
4. 根据 `language`、`department`、`tags` 做 filter。
5. 根据 ES hit 中的 `assetId` 回查 MySQL：
   - `code_asset`
   - `asset_feedback_stat`
   - `code_asset_tag`
   - `code_asset_structure`
   - `code_asset_caution`
6. 组装前端需要的 `SearchResult`。

#### 第二阶段：加入 pgvector 语义召回

1. 使用与模块二一致的 Embedding provider 把 `query` 转为向量。
2. 查询 `code_asset_embedding`：
   - `embedding <=> queryEmbedding` 按距离排序。
3. 与 ES 召回结果合并。
4. 对重复 asset/chunk 去重。
5. 根据以下因素重排：
   - ES 分数
   - 向量相似度
   - 复用次数
   - 点击反馈
   - 资产状态是否 ONLINE
6. 返回统一的 `trust` 和 `matchReason`。

#### 第三阶段：反馈增强

1. 点击记录参与排序。
2. 高频搜索词进入 Redis 热榜。
3. 低质量资产被举报或下线后不参与搜索。

### 5.1.8 涉及表和索引

#### MySQL

| 表 | 用途 |
|---|---|
| `code_asset` | 资产主表，保存资产名称、代码、摘要、状态等 |
| `code_asset_tag` | 资产标签 |
| `code_asset_structure` | JavaParser 结构树 |
| `code_asset_caution` | 复用注意事项 |
| `asset_feedback_stat` | 复用次数、点赞、点踩、收藏等统计 |
| `search_query_stat` | 搜索词统计 |
| `user_search_history` | 用户搜索历史 |
| `search_result_click` | 搜索结果点击记录 |

#### Elasticsearch

建议索引名：

```text
ai_code_hub_assets
```

建议字段：

| 字段 | 类型 | 说明 |
|---|---|---|
| assetId | long | 资产 ID |
| chunkId | keyword | 代码片段 ID |
| assetName | text + keyword | 资产名 |
| language | keyword | 语言 |
| department | keyword | 部门 |
| framework | keyword | 框架 |
| filePath | keyword | 文件路径 |
| tags | keyword | 标签 |
| cautions | text | 注意事项 |
| summary | text | 摘要 |
| className | keyword | 类名 |
| methodName | keyword | 方法名 |
| codeChunk | text | 代码片段 |
| searchText | text | 聚合检索文本 |
| updatedAt | date | 更新时间 |

#### pgvector

建议表名：

```text
code_asset_embedding
```

建议字段：

| 字段 | 类型 | 说明 |
|---|---|---|
| id | bigserial | 主键 |
| asset_id | bigint | 资产 ID |
| asset_name | varchar | 资产名 |
| language | varchar | 语言 |
| summary | text | 摘要 |
| chunk_id | varchar | chunk ID |
| class_name | varchar | 类名 |
| method_name | varchar | 方法名 |
| chunk_content | text | 代码片段 |
| embedding_text | text | 用于生成向量的文本 |
| embedding | vector(N) | 语义向量，维度必须与 Embedding 模型一致 |
| created_at | timestamp | 创建时间 |

---

## 5.2 记录搜索结果点击

```http
POST /api/v1/search/click
```

### 5.2.1 接口说明

用户点击某个搜索结果后，前端调用该接口记录点击行为。

点击行为用于：

1. 统计资产复用热度。
2. 分析搜索结果质量。
3. 后续参与混合检索重排。
4. 支撑模块四的数据反馈与看板。

### 5.2.2 请求体

```json
{
  "searchId": "SEARCH-20260426-8F3A2C10",
  "query": "订单风控规则怎么复用",
  "assetId": 1024,
  "rankNo": 1
}
```

### 5.2.3 请求参数说明

| 字段 | 类型 | 必填 | 说明 |
|---|---|---:|---|
| searchId | string | 建议 | 搜索接口返回的搜索 ID |
| query | string | 是 | 本次搜索词 |
| assetId | number | 是 | 被点击资产 ID |
| rankNo | integer | 是 | 点击时结果所在排名，从 1 开始 |

### 5.2.4 响应示例

```json
{
  "code": 0,
  "message": "success",
  "data": null
}
```

### 5.2.5 涉及表

#### `search_result_click`

主要写入字段：

| 字段 | 来源 |
|---|---|
| user_id | 当前登录用户 ID |
| query_text | request.query |
| asset_id | request.assetId |
| rank_no | request.rankNo |

---

## 6. 前后端一致性要求

### 6.1 前端类型契约

前端 `SearchResult` 类型必须至少包含：

```ts
type SearchResult = {
  id: string;
  assetId: number;
  title: string;
  language: string;
  department: string;
  trust: number;
  reuseCount: number;
  matchReason: string[];
  summary: string;
  code: string;
  tree: string[];
  cautions: string[];
};
```

### 6.2 后端实现约束

如果保留或继续开发当前后端 `search` 包，必须满足：

1. 接口路径与本文档一致。
2. 请求字段与前端 `actions.ts` 一致。
3. 响应字段与前端 `SearchResult` 类型一致。
4. 不允许返回 mock 假数据。
5. 搜索失败时返回明确错误，前端展示错误。
6. 初期可以只做 ES + MySQL，但方法命名和响应结构要为 pgvector 召回预留。
7. 后续接入 pgvector 时，查询向量维度必须和模块二 Embedding 维度一致。
8. `assetId` 必须稳定返回，前端用于展示资产 ID，并作为模块四智能适配入口参数。
9. `pageNum` 和 `pageSize` 必须真实生效，前端按分页按钮翻页，不做无限滚动。

### 6.3 模块三到模块四衔接

模块三搜索结果展示的是命中片段 `code`，不是完整源码。用户只想查看、复制或下载原始源码时，搜索页使用 `assetId` 调用资产详情/源码下载接口：

```http
GET /api/v1/assets/{assetId}
GET /api/v1/assets/{assetId}/source/download
```

模块四需要完整源码时，应使用搜索结果里的 `assetId` 调用模块四适配接口，后端再从 `code_asset.code_content` 读取完整源码。

前端衔接方式：

```text
/search 选中资产
  ↓
展示 assetId
  ↓
查看完整源码 / 复制源码 / 下载源码
  ↓
可选点击“送去智能适配”
  ↓
跳转 /adapt?assetId={assetId}
  ↓
模块四根据 assetId 读取完整源码并适配
```

### 6.4 当前后端初版实现边界

当前后端已有初版 `search` 包时，它应被视为模块三草稿实现，不是最终验收版本。

已覆盖：

- `/api/v1/search/hybrid`
- `/api/v1/search/click`
- ES multi_match
- language / department / tags filter
- MySQL 补齐结构树、注意事项、复用次数
- 搜索历史和点击记录

尚未覆盖或需要后续增强：

- pgvector 语义向量召回
- ES 与向量结果合并重排
- 搜索历史查询接口
- 热门搜索词接口
- Redis 热榜
- 举报/下线资产过滤策略

---

## 7. 联调验收清单

1. 前端 `/search` 页面不再 import mock searchResults。
2. 未登录访问搜索接口应返回未授权错误。
3. 输入空 query 时前端提示“请输入搜索需求”。
4. 搜索接口失败时前端展示真实错误，不出现假数据。
5. 模块二成功上传并处理资产后，ES 中存在 `ai_code_hub_assets` 文档。
6. 搜索资产名、类名、方法名、摘要关键词时可以返回真实结果。
7. 点击搜索结果后，`search_result_click` 新增记录。
8. `search_query_stat` 和 `user_search_history` 能记录搜索行为。
9. 启用 Embedding 后，模块二写入的 `code_asset_embedding.embedding` 不为空。
10. 后续接入 pgvector 召回后，自然语言搜索能命中非关键词完全一致的代码片段。
11. 前端搜索结果必须展示 `assetId`，并提供“送去智能适配”入口跳转 `/adapt?assetId={assetId}`。
12. 搜索结果多于一页时，前端通过上一页/下一页分页查看，不使用无限下拉。
13. 搜索页选中结果后可以通过 `GET /api/v1/assets/{assetId}` 查看完整源码，并通过 `/api/v1/assets/{assetId}/source/download` 下载原始源码。
14. 模块四页面通过 URL 中的 `assetId` 读取完整源码并发起适配。

---

## 8. 当前阶段结论

模块三当前以前端真实调用和接口契约为准：

- 前端已经按真实接口接入 `/search/hybrid` 和 `/search/click`。
- 文档定义了模块三后端需要遵守的接口协议。
- 当前后端若保留 `search` 包，只能作为初版实现继续演进，不能反过来要求前端或文档迁就未设计完整的实现。
- 完整模块三最终目标仍是产品原型中的“双路召回 + 合并重排”：Elasticsearch 负责符号/全文检索，pgvector 负责自然语言语义检索。
