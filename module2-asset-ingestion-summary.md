# AI Code Hub 模块二资产摄入实现总结

## 1. 目标定位

模块二不是单纯的代码上传表单，而是整个平台“代码资产可检索、可复用、可适配”的数据入口。结合项目原型和 `module2-asset-upload-api.md`，最终实现采用：

1. 上传接口只做参数校验、资产记录入库、任务记录入库，并立即返回 `taskId`。
2. 数据库事务提交后，再启动后台异步摄入流水线。
3. 前端拿到 `taskId` 后短轮询任务状态，展示阶段、进度、摘要、标签和失败原因。
4. 后台流水线负责 AST 解析、摘要生成、标签/注意事项落库、pgvector 入库、Elasticsearch 索引写入和状态更新。

这样保证用户交互不被长耗时任务阻塞，也为后续搜索、智能适配、工作台看板提供统一资产数据。

## 2. 技术栈

### 后端

- Java 11 编译目标
- Spring Boot 2.6.13
- Spring MVC
- Spring `@Async`
- Spring Transaction `afterCommit`
- MyBatis
- MySQL：主业务库，保存用户、资产、任务、标签、结构树、注意事项等结构化数据
- PostgreSQL + pgvector：向量库，保存代码 chunk 元数据、embedding_text 和可选 embedding
- Elasticsearch 8 Java Client：全文和符号倒排索引
- JavaParser：Java AST 解析
- LangChain4j：对接 OpenAI-compatible Chat Model 生成摘要、标签和注意事项
- JWT：接口认证

### 前端

- Next.js App Router
- React
- Server Actions
- Tailwind CSS
- Framer Motion
- JWT Cookie 登录态

## 3. 核心接口

### 上传资产

```http
POST /api/v1/assets/upload
Authorization: Bearer <token>
```

请求体：

```json
{
  "assetName": "OrderRiskRuleEngine.java",
  "language": "Java",
  "codeContent": "public class OrderRiskRuleEngine { ... }",
  "department": "研发效能平台",
  "framework": "Spring Boot",
  "filePath": "src/main/java/com/example/OrderRiskRuleEngine.java"
}
```

返回：

```json
{
  "code": 0,
  "message": "success",
  "data": {
    "taskId": "TASK-20260425-XXXX"
  }
}
```

### 查询任务状态

```http
GET /api/v1/assets/tasks/{taskId}
```

返回任务状态、进度、阶段、摘要、标签和错误信息。

### 查询任务列表

```http
GET /api/v1/assets/tasks?pageNum=1&pageSize=10&status=PROCESSING
```

用于上传页历史任务、工作台任务列表等场景。

### 查询资产详情

```http
GET /api/v1/assets/{assetId}
```

返回资产基础信息、原始代码、摘要、标签、结构树、注意事项和复用统计。

## 4. 后端实现思路

### 4.1 上传事务

上传服务执行：

1. 获取当前登录用户。
2. 校验 `assetName`、`language`、`codeContent`。
3. 插入 `code_asset`，资产状态为 `PROCESSING`。
4. 插入 `asset_ingest_task`，任务状态为 `PENDING`，进度为 `5`，阶段为 `SUBMITTED`。
5. 注册 `TransactionSynchronization.afterCommit` 回调。
6. HTTP 接口立即返回 `taskId`。
7. 数据库事务提交后，回调中启动异步摄入任务。

使用 `afterCommit` 是为了避免异步线程提前读取尚未提交的 `code_asset`，导致 `asset not found`。

### 4.2 异步摄入流水线

后台任务阶段：

1. `AST_PARSING / 25`：JavaParser 解析类、字段、方法、结构树和代码片段。
2. `LLM_SUMMARIZING / 55`：LangChain4j 调 Chat Model 生成摘要、标签、注意事项；失败时降级为本地规则摘要。
3. 写入 `code_asset_structure`、`code_asset_tag`、`code_asset_caution`。
4. `VECTORIZING / 80`：写入 pgvector 表。
5. `PERSISTING / 95`：写入 Elasticsearch 索引。
6. 成功后资产状态变为 `ONLINE`，任务状态变为 `SUCCESS / COMPLETED / 100`。
7. 失败后资产状态变为 `FAILED`，任务状态变为 `FAILED`，并记录截断后的 `error_message`。

### 4.3 数据源设计

项目有两个数据库职责：

- MySQL：主业务库。
- PostgreSQL/pgvector：向量库。

因此后端显式声明：

- `@Primary @Bean("dataSource")`：MySQL，给 MyBatis 和业务 SQL 使用。
- `@Bean("vectorDataSource")`：PostgreSQL，只给 `vectorJdbcTemplate` 使用。

这避免了 Spring Boot 因为发现 pgvector `DataSource` 后跳过 MySQL 自动配置，导致登录注册等业务 SQL 打到 PostgreSQL。

## 5. 前端实现思路

上传页：

1. 用户拖入文件或粘贴代码。
2. 点击提交资产。
3. Server Action 调用 `POST /api/v1/assets/upload`。
4. 成功后保存 `taskId` 并展示初始任务。
5. 每 3 秒调用 `GET /api/v1/assets/tasks/{taskId}`。
6. 任务处于 `PENDING` 或 `PROCESSING` 时继续轮询。
7. 任务进入 `SUCCESS`、`FAILED`、`CANCELLED` 后停止轮询。

前端现在不再用 mock 任务掩盖接口失败。真实接口失败时直接展示错误，方便开发期定位 MySQL、pgvector、ES、模型配置等问题。

## 6. DeepSeek 和 Embedding 配置说明

DeepSeek 可以作为 OpenAI-compatible Chat Model 使用，适合做：

- 资产摘要
- 标签生成
- 注意事项生成
- 使用场景说明

但 DeepSeek 当前不提供 OpenAI embeddings 接口里的 `text-embedding-3-small` 这类 Embedding 模型。也就是说，不能把 DeepSeek 的 base-url 配给 embedding，再让它调用 `text-embedding-3-small`。

错误配置示例：

```properties
app.langchain.embedding-base-url=https://api.deepseek.com/v1
app.langchain.embedding-model=text-embedding-3-small
```

合理配置是把 Chat 和 Embedding 拆开：

```properties
app.langchain.chat-enabled=true
app.langchain.chat-api-key=${DEEPSEEK_API_KEY:}
app.langchain.chat-base-url=https://api.deepseek.com/v1
app.langchain.chat-model=deepseek-chat

app.langchain.embedding-enabled=false
```

如果后续要真实生成向量，应接入支持 Embedding 的服务，例如 OpenAI 或其他兼容 OpenAI Embedding API 的服务：

```properties
app.langchain.embedding-enabled=true
app.langchain.embedding-api-key=${EMBEDDING_API_KEY:}
app.langchain.embedding-base-url=https://api.openai.com/v1
app.langchain.embedding-model=text-embedding-3-small
app.langchain.embedding-dimensions=1536
```

当 `embedding-enabled=false` 时，模块二仍会把代码 chunk、摘要、类名、方法名和 `embedding_text` 写入 pgvector 表，只是 `embedding` 字段为空。这样模块二可以完整跑通，后续补 Embedding provider 后再重算向量。

## 7. 当前边界

已完成：

- 上传接口立即返回 `taskId`
- 任务状态查询和列表查询
- 前端短轮询
- JavaParser AST 解析
- LangChain4j Chat 摘要生成及降级
- pgvector chunk 元数据入库，可选 embedding
- Elasticsearch 索引写入
- 工作台最近资产摘要换行修复
- 上传按钮轮询闪烁修复
- MySQL/pgvector 数据源隔离
- 异步任务 afterCommit 启动

未做：

- Redis 热点统计
- 模块三搜索接口的混合检索
- 模块四智能适配代码生成
- SSE 实时推送
- 对已入库但 embedding 为空的历史 chunk 做批量重算
