# AI Code Hub - 模块4：代码智能适配接口文档

## 1. 模块说明

### 1.1 模块名称

代码智能适配 Agent / Context-Aware Code Adaptation

### 1.2 模块定位

模块四负责把模块三找到的参考代码资产，结合用户当前项目的技术栈、分层规范、异常处理、日志要求、命名风格等上下文，改写为更适合当前项目落地的代码。

根据项目原型，模块四的核心价值不是再次搜索代码，而是：

1. 接收一个已沉淀的代码资产 `assetId`。
2. 读取该资产的完整源码，而不是只读取搜索命中的片段。
3. 接收用户描述的目标项目上下文。
4. 调用大模型生成适配后的代码。
5. 通过 SSE 将结果流式推送到前端。
6. 将输入、输出和任务状态写入 `adapt_task`，便于追踪和恢复。

---

## 2. 前端接入策略

### 2.1 当前前端页面

页面位置：

```text
E:\ai-code-hub\ai_code_hub_front\src\app\adapt\page.tsx
```

### 2.2 数据策略

模块四前端不使用 mock 适配结果。

```text
前端提交 assetId 和 projectContext。
后端读取完整资产源码并执行适配。
接口失败时展示真实错误。
模型不可用时后端返回明确降级结果或错误，不用假数据冒充成功。
```

### 2.3 JWT 与 SSE

前端 JWT 存在 httpOnly cookie 中，浏览器端 JavaScript 不能直接读取。因此前端通过 Next Route Handler 代理 SSE 请求：

```text
浏览器 /adapt 页面
  -> POST /api/adapt/stream
  -> Next route 读取 httpOnly cookie
  -> 转发 POST /api/v1/agent/adapt/stream
  -> 将后端 SSE stream 原样返回浏览器
```

### 2.4 模块三跳转

模块三搜索结果会展示 `assetId`，并提供“送去智能适配”入口：

```text
/search
  -> /adapt?assetId={assetId}
```

模块四页面读取 URL 中的 `assetId` 后自动填入资产 ID 输入框。用户补充目标项目上下文后，即可发起完整源码适配。

如果用户只需要原始源码，不需要 AI 改写，应在模块三搜索页使用“查看完整源码 / 复制源码 / 下载源码”，对应后端接口为 `GET /api/v1/assets/{assetId}` 和 `GET /api/v1/assets/{assetId}/source/download`。

### 3.1 认证方式

模块四接口需要登录态，统一使用 JWT：

```http
Authorization: Bearer <token>
```

### 3.2 非流式响应结构

```json
{
  "code": 0,
  "message": "success",
  "data": {}
}
```

### 3.3 SSE 事件格式

```text
event: delta
data: {"text":"..."}
```

事件类型：

| event | 说明 |
|---|---|
| `meta` | 任务元数据，如 `taskId`、`assetId`、`assetName` |
| `delta` | 增量输出文本 |
| `done` | 任务完成 |
| `error` | 任务失败 |

---

## 4. 接口总览

| 接口 | 方法 | 说明 | 当前阶段优先级 |
|---|---|---|---|
| `/api/v1/agent/adapt/stream` | POST | SSE 流式代码适配 | 必须 |
| `/api/v1/agent/adapt/tasks/{taskId}` | GET | 查询适配任务结果 | 建议 |

---

## 5. 接口详情

## 5.1 流式代码适配

```http
POST /api/v1/agent/adapt/stream
Authorization: Bearer <token>
Content-Type: application/json
Accept: text/event-stream
```

### 5.1.1 请求体

```json
{
  "assetId": 1,
  "projectContext": "目标项目使用 Spring Boot 2.6 + Java 11，请改成 Controller + Service 分层，并保留当前项目 Result 返回结构。",
  "preferFullCode": true
}
```

### 5.1.2 请求参数说明

| 字段 | 类型 | 必填 | 说明 |
|---|---|---:|---|
| `assetId` | number | 是 | 要适配的代码资产 ID |
| `projectContext` | string | 是 | 目标项目上下文/改写规则 |
| `preferFullCode` | boolean | 否 | 是否优先使用完整源码，默认 true |

当前阶段后端始终优先读取 `code_asset.code_content` 完整源码。`preferFullCode` 保留用于后续支持只改写命中片段。

### 5.1.3 SSE 响应示例

```text
event: meta
data: {"taskId":"ADAPT-20260427-8F3A2C10","assetId":1,"assetName":"OrderRiskRuleEngine.java"}

event: delta
data: {"text":"```java\n"}

event: delta
data: {"text":"@Service\n"}

event: done
data: {"taskId":"ADAPT-20260427-8F3A2C10","status":"SUCCESS"}
```

### 5.1.4 后端处理流程

```text
校验登录态
  ↓
校验 assetId / projectContext
  ↓
读取完整资产源码 code_asset.code_content
  ↓
插入 adapt_task，状态 PENDING
  ↓
发送 meta 事件
  ↓
状态改为 STREAMING
  ↓
组装 Prompt 调用模型
  ↓
按小块发送 delta 事件
  ↓
写入 output_code，状态 SUCCESS
  ↓
发送 done 事件
```

### 5.1.5 模型不可用策略

如果未配置 Chat Model 或模型调用失败，后端会返回规则化降级结果，内容包括：

1. 原始代码。
2. 用户目标上下文。
3. 明确提示当前未完成真实 AI 改写。
4. 建议人工确认的适配点。

这样避免前端一直等待，也避免继续展示 mock 假结果。

---

## 5.2 查询适配任务

```http
GET /api/v1/agent/adapt/tasks/{taskId}
Authorization: Bearer <token>
```

### 5.2.1 响应示例

```json
{
  "code": 0,
  "message": "success",
  "data": {
    "taskId": "ADAPT-20260427-8F3A2C10",
    "assetId": 1,
    "assetName": "OrderRiskRuleEngine.java",
    "projectContext": "目标项目使用 Spring Boot 2.6 + Java 11...",
    "inputCode": "public class OrderRiskRuleEngine { ... }",
    "outputCode": "@Service\npublic class OrderRiskRuleService { ... }",
    "status": "SUCCESS",
    "errorMessage": null,
    "createdAt": "2026-04-27T00:30:00",
    "updatedAt": "2026-04-27T00:31:00"
  }
}
```

---

## 6. 涉及数据表

### `adapt_task`

| 字段 | 来源 |
|---|---|
| `task_id` | 后端生成 |
| `asset_id` | request.assetId |
| `user_id` | 当前登录用户 |
| `project_context` | request.projectContext |
| `input_code` | `code_asset.code_content` 快照 |
| `output_code` | 模型输出结果 |
| `status` | PENDING / STREAMING / SUCCESS / FAILED |
| `error_message` | 失败原因 |

---

## 7. 当前阶段边界

已实现目标：

- 使用完整源码作为适配输入。
- 模块三搜索页已提供原始源码查看、复制和下载入口，用户无需 AI 加工时不必进入模块四。
- 支持 SSE 输出。
- 支持任务落库。
- 前端不再使用 mock 适配结果。

当前阶段不做：

- 模块三搜索页一键跳转模块四。
- 真正 token-by-token 的模型流式输出。
- 多轮对话式适配。
- 自动写回资产库。

后续增强：

- 接入 `StreamingChatLanguageModel` 实现真正模型流式输出。
- 从模块三搜索结果携带 `assetId` 跳转 `/adapt?assetId=...`。
- 增加适配历史列表。
- 支持用户选择“完整源码”或“命中片段”作为输入。
