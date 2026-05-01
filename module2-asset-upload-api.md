# AI Code Hub - 资产上传模块接口文档

## 1. 模块说明

### 1.1 模块名称
资产上传 Asset Upload / Asset Ingestion

### 1.2 模块定位
资产上传模块负责把研发人员提交的代码内容沉淀为平台可复用的代码资产。

根据项目原型，上传接口不应该阻塞等待完整解析完成，而应该：

1. 用户提交代码。
2. 后端先创建资产记录和异步任务记录。
3. 上传接口立即返回 `taskId`。
4. 后续解析、总结、向量化、入库等动作在后台任务中推进。
5. 前端通过任务查询接口短轮询任务状态。

当前阶段先完成 CRUD 类接口和前端真实接口接入；JavaParser、LangChain、Embedding、ES、向量数据库、Redis 等能力按后续模块分阶段实现。

从完整项目设计看，资产上传不是简单把代码存进 SQL，而是后续检索链路的数据入口：

- SQL：保存资产元数据、状态、任务、权限、统计等结构化业务数据。
- JavaParser：把 Java 代码解析为类、方法、字段、调用关系、结构树和代码片段。
- ES：保存代码全文、类名、方法名、注释、标签、摘要等倒排索引，用于关键词、符号、代码块快速检索。
- 向量数据库：保存代码片段、摘要、使用场景的 Embedding，用于自然语言语义检索。
- Redis：承载热搜、点赞、浏览量等高频计数和热点缓存。

也就是说，上传模块当前先落 SQL 和任务表，后续异步流水线会继续补齐结构解析、ES 建索引、向量入库和热点统计。

---

## 2. 前端接入策略

### 2.1 当前前端页面

页面位置：

```text
E:\ai-code-hub\ai_code_hub_front\src\app\assets\upload\page.tsx
```

接口调用位置：

```text
E:\ai-code-hub\ai_code_hub_front\src\app\assets\upload\actions.ts
```

### 2.2 数据策略

当前实现采用“真实后端接口优先，不再用 mock 掩盖后端错误”的策略：

```text
优先调用真实后端接口。
如果接口返回成功，则使用接口返回数据。
如果接口失败，则展示后端错误或网络错误，方便开发联调定位问题。
```

早期原型允许“失败后 mock 平替”以便前端先行开发；模块二进入真实异步摄入链路后，上传页不再使用 mock 任务兜底，避免把 MySQL、pgvector、Elasticsearch、模型调用等问题误判为处理成功。

---

## 3. 通用规范

### 3.1 认证方式
资产上传模块接口需要登录态，统一使用 JWT：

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

---

## 4. 接口总览

| 接口 | 方法 | 说明 | 当前阶段优先级 |
|---|---|---|---|
| `/api/v1/assets/upload` | POST | 提交代码资产，立即返回任务 ID | 必须 |
| `/api/v1/assets/tasks/{taskId}` | GET | 查询单个上传解析任务状态 | 必须 |
| `/api/v1/assets/tasks` | GET | 查询当前用户上传任务列表 | 建议 |
| `/api/v1/assets/{assetId}` | GET | 查询资产详情和完整源码 | 建议 |
| `/api/v1/assets/{assetId}/source/download` | GET | 下载资产原始源码 | 建议 |

当前前端上传页主要使用：

1. `POST /api/v1/assets/upload`
2. `GET /api/v1/assets/tasks/{taskId}`
3. 兜底尝试 `GET /api/v1/assets/tasks?pageNum=1&pageSize=1`

---

## 5. 接口详情

## 5.1 提交代码资产

```http
POST /api/v1/assets/upload
```

### 5.1.1 接口说明
用户粘贴或上传代码后，调用该接口提交资产。

该接口不等待完整解析完成，只负责：

1. 校验请求参数。
2. 插入 `code_asset` 初始记录。
3. 插入 `asset_ingest_task` 任务记录。
4. 返回 `taskId`。
5. 在当前数据库事务提交后启动后台异步任务，后台任务后续更新任务进度和资产状态。

### 5.1.2 请求体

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

### 5.1.3 请求参数说明

| 字段 | 类型 | 必填 | 说明 |
|---|---|---:|---|
| assetName | string | 是 | 资产名称，通常是文件名或类名 |
| language | string | 是 | 代码语言，如 Java、TypeScript、Go |
| codeContent | string | 是 | 代码内容 |
| department | string | 否 | 所属团队，不传可使用默认值 |
| framework | string | 否 | 框架信息，如 Spring Boot |
| filePath | string | 否 | 原始文件路径 |

### 5.1.4 返回值

```json
{
  "code": 0,
  "message": "success",
  "data": {
    "taskId": "TASK-20260424-000001"
  }
}
```

### 5.1.5 data 字段说明

| 字段 | 类型 | 说明 |
|---|---|---|
| taskId | string | 后端生成的异步解析任务 ID |

### 5.1.6 涉及表

#### `code_asset`
插入资产初始记录。

主要写入字段：

| 字段 | 来源 |
|---|---|
| asset_name | request.assetName |
| language | request.language |
| department | request.department 或默认值 |
| source_type | 固定 `MANUAL_UPLOAD` |
| code_content | request.codeContent |
| summary | 初始可写 `等待解析` |
| framework | request.framework |
| file_path | request.filePath |
| status | 初始 `PROCESSING` |
| created_by | 当前登录用户 ID |

#### `asset_ingest_task`
插入任务记录。

主要写入字段：

| 字段 | 来源 |
|---|---|
| task_id | 后端生成 |
| task_type | 固定 `ASSET_INGEST` |
| asset_id | code_asset.id |
| asset_name | request.assetName |
| language | request.language |
| owner_name | 当前用户昵称或用户名 |
| status | 初始 `PENDING`，异步任务开始后改为 `PROCESSING` |
| progress | 初始 `5` |
| current_stage | 初始 `SUBMITTED` |
| current_stage_desc | 初始 `已提交` |
| created_by | 当前登录用户 ID |

### 5.1.7 实现思路

Controller 接收 `UploadAssetRequest` 后调用 Service。

Service 逻辑：

```text
获取当前登录用户 ID
  ↓
校验 assetName / language / codeContent
  ↓
插入 code_asset，状态为 PROCESSING
  ↓
生成 taskId
  ↓
插入 asset_ingest_task，状态为 PENDING，进度为 5
  ↓
注册事务 afterCommit 回调，确保资产和任务记录提交成功后再启动异步处理
  ↓
返回 taskId
```

### 5.1.8 后台处理边界
上传接口本身只负责落库和返回 `taskId`，不在 HTTP 请求线程里做解析、模型调用、ES 写入或向量入库。

本项目当前实现已经把原型中的资产摄入能力接入到后台异步流水线：

- JavaParser AST 解析：拆出类、方法、字段、结构树和代码片段。
- 大模型总结：通过 LangChain4j 调用 OpenAI-compatible Chat Model 生成摘要、标签和注意事项；未配置或调用失败时降级为本地规则摘要。
- Embedding 向量化：仅在配置了真实 Embedding provider 时生成向量；未配置时仍写入 pgvector chunk 元数据，`embedding` 留空。
- ES 建索引：对 assetName、language、tags、summary、codeChunk、className、methodName 等字段建立索引。
- 向量数据库入库：保存代码片段、摘要、类名、方法名和 embedding_text，用于后续语义检索。
- Redis 热点计数：仍属于后续模块，本模块暂不实现。

这样既保持上传接口立即返回，也让模块二成为后续检索、适配、看板模块的数据入口。

---

## 5.2 查询单个任务状态

```http
GET /api/v1/assets/tasks/{taskId}
```

### 5.2.1 接口说明
根据任务 ID 查询上传解析任务状态。

前端在上传成功后可以用该接口短轮询进度。

### 5.2.2 路径参数

| 参数 | 类型 | 必填 | 说明 |
|---|---|---:|---|
| taskId | string | 是 | 上传接口返回的任务 ID |

### 5.2.3 返回值

```json
{
  "code": 0,
  "message": "success",
  "data": {
    "taskId": "TASK-20260424-000001",
    "taskType": "ASSET_INGEST",
    "assetId": 1001,
    "assetName": "OrderRiskRuleEngine.java",
    "language": "Java",
    "ownerName": "张三",
    "status": "PROCESSING",
    "progress": 25,
    "currentStage": "AST_PARSING",
    "currentStageDesc": "AST 解析中",
    "errorMessage": null,
    "summary": "等待 AI 总结生成",
    "tags": ["风控", "策略模式"],
    "createdAt": "2026-04-24T15:30:00",
    "updatedAt": "2026-04-24T15:31:00"
  }
}
```

### 5.2.4 涉及表

主要查询：

- `asset_ingest_task`
- `code_asset_tag`

如果需要展示资产摘要，也可以关联：

- `code_asset`

### 5.2.5 实现思路

```text
根据 taskId 查询 asset_ingest_task
  ↓
确认任务属于当前登录用户
  ↓
如果有关联 assetId，则查询 code_asset_tag
  ↓
组装任务状态 VO 返回
```

---

## 5.3 查询任务列表

```http
GET /api/v1/assets/tasks
```

### 5.3.1 接口说明
查询当前用户上传解析任务列表。

该接口可以给上传页、工作台轮询、任务历史列表复用。

### 5.3.2 Query 参数

| 参数 | 类型 | 必填 | 默认值 | 说明 |
|---|---|---:|---|---|
| pageNum | integer | 否 | 1 | 页码 |
| pageSize | integer | 否 | 10 | 每页数量 |
| status | string | 否 | - | 任务状态 |

### 5.3.3 返回值

```json
{
  "code": 0,
  "message": "success",
  "data": {
    "list": [
      {
        "taskId": "TASK-20260424-000001",
        "taskType": "ASSET_INGEST",
        "assetId": 1001,
        "assetName": "OrderRiskRuleEngine.java",
        "language": "Java",
        "ownerName": "张三",
        "status": "PROCESSING",
        "progress": 25,
        "currentStage": "AST_PARSING",
        "currentStageDesc": "AST 解析中",
        "errorMessage": null,
        "summary": "等待 AI 总结生成",
        "tags": ["风控", "策略模式"],
        "createdAt": "2026-04-24T15:30:00",
        "updatedAt": "2026-04-24T15:31:00"
      }
    ],
    "total": 1,
    "pageNum": 1,
    "pageSize": 10
  }
}
```

### 5.3.4 涉及表

- `asset_ingest_task`
- `code_asset_tag`

### 5.3.5 实现思路

```text
获取当前登录用户 ID
  ↓
按 created_by 查询 asset_ingest_task
  ↓
可选按 status 过滤
  ↓
分页返回
  ↓
批量补充 tags
```

---

## 5.4 查询资产详情

```http
GET /api/v1/assets/{assetId}
```

### 5.4.1 接口说明
查询单个代码资产详情。

当前上传页不是必须依赖该接口，但搜索页和后续资产详情页会使用。

### 5.4.2 返回内容建议

包括：

- 资产基础信息
- 原始代码
- 摘要
- 标签
- 结构树
- 注意事项
- 复用统计

### 5.4.3 涉及表

- `code_asset`
- `code_asset_tag`
- `code_asset_structure`
- `code_asset_caution`
- `asset_feedback_stat`

### 5.4.4 源码下载

```http
GET /api/v1/assets/{assetId}/source/download
Authorization: Bearer <token>
```

该接口复用资产详情的权限和查询逻辑，返回 `code_asset.code_content` 原始源码。

响应头：

```http
Content-Type: text/plain; charset=UTF-8
Content-Disposition: attachment; filename="{assetName}"
```

搜索页如果只需要查看、复制或下载原始源码，不需要进入模块四智能适配流程，可以直接使用该接口。

---

## 6. 状态枚举

### 6.1 任务状态

| 状态 | 说明 |
|---|---|
| PENDING | 等待处理 |
| PROCESSING | 处理中 |
| SUCCESS | 处理成功 |
| FAILED | 处理失败 |
| CANCELLED | 已取消 |

### 6.2 任务阶段

| 阶段 | 说明 | 建议进度 |
|---|---|---:|
| SUBMITTED | 已提交 | 5 |
| AST_PARSING | AST 解析中 | 25 |
| LLM_SUMMARIZING | AI 总结中 | 55 |
| VECTORIZING | 向量化中 | 80 |
| PERSISTING | 入库中 | 95 |
| COMPLETED | 已完成 | 100 |
| FAILED | 失败 | 当前进度不变 |

### 6.3 资产状态

| 状态 | 说明 |
|---|---|
| DRAFT | 草稿 |
| PROCESSING | 解析中 |
| ONLINE | 已上线，可检索 |
| OFFLINE | 已下线 |
| REJECTED | 审核拒绝 |
| FAILED | 解析失败 |

---

## 7. 粗线条逻辑流程

```text
用户进入上传页
  ↓
拖入文件或粘贴代码
  ↓
点击提交资产
  ↓
前端调用 POST /api/v1/assets/upload
  ↓
后端写入 code_asset 初始记录
  ↓
后端写入 asset_ingest_task 任务记录，状态为 PENDING
  ↓
后端注册 afterCommit 回调
  ↓
接口立即返回 taskId
  ↓
数据库事务提交后，后台异步流水线推进：
  1. JavaParser 解析 AST
  2. 拆分代码结构和方法级代码片段
  3. 大模型生成摘要、场景、注意事项
  4. 写入 code_asset_structure / code_asset_tag / code_asset_caution
  5. 写入 ES 倒排索引，支持关键词、类名、方法名、代码块检索
  6. 写入向量数据库，支持自然语言语义检索
  7. 更新任务 progress/currentStage/status
  ↓
前端通过 GET /api/v1/assets/tasks/{taskId} 每 3 秒短轮询任务状态
  ↓
任务完成后资产状态变为 ONLINE
  ↓
工作台、搜索页、智能适配模块可以使用该资产
```

---

## 8. 当前实现边界

### 8.1 当前阶段已做

- 上传接口 CRUD 骨架
- 资产记录入库
- 任务记录入库
- 任务状态查询
- 前端真实接口接入和短轮询
- JavaParser AST 解析
- LangChain4j Chat Model 摘要生成，支持本地规则降级
- pgvector chunk 元数据入库，支持可选真实 embedding
- Elasticsearch 索引写入

### 8.2 当前阶段暂不做

- Redis 热点统计
- SSE 流式生成
- 搜索模块的混合检索接口
- 智能适配模块的代码改写接口

### 8.3 模型配置边界

DeepSeek 当前可作为 OpenAI-compatible Chat Model 使用，例如 `deepseek-chat`，适合生成资产摘要、标签和注意事项。

DeepSeek 不提供 OpenAI embeddings 接口里的 `text-embedding-3-small` 这类 embedding 模型。因此不能把：

```properties
app.langchain.embedding-base-url=https://api.deepseek.com/v1
app.langchain.embedding-model=text-embedding-3-small
```

当成可用配置。合理配置方式是：

```properties
app.langchain.chat-enabled=true
app.langchain.chat-api-key=${DEEPSEEK_API_KEY:}
app.langchain.chat-base-url=https://api.deepseek.com/v1
app.langchain.chat-model=deepseek-chat

app.langchain.embedding-enabled=false
```

如果后续要生成真实向量，再单独接入 OpenAI 或其他支持 Embedding 的 OpenAI-compatible 服务：

```properties
app.langchain.embedding-enabled=true
app.langchain.embedding-api-key=${EMBEDDING_API_KEY:}
app.langchain.embedding-base-url=https://api.openai.com/v1
app.langchain.embedding-model=text-embedding-3-small
app.langchain.embedding-dimensions=1536
```

当 `embedding-enabled=false` 时，模块二仍会把代码片段、摘要、类名、方法名和 `embedding_text` 写入 pgvector 表，只是 `embedding` 字段为空，后续补齐 Embedding provider 后可重算向量。
