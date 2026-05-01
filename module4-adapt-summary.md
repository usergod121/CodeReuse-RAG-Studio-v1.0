# AI Code Hub 模块四代码智能适配实现总结

## 1. 目标定位

模块四负责把模块三检索到的代码资产改写为适合当前项目落地的代码。它不是搜索引擎本身，也不是原始源码下载器，而是“资产复用”的最后一步：基于 `assetId` 找到完整源码，再结合用户输入的目标项目上下文，输出适配后的代码。用户只想获取原始源码时，应优先使用模块三搜索页的查看、复制和下载源码入口。

结合产品原型和 `module4-adapt-api.md`，当前实现采用：

1. 模块三搜索页展示 `assetId`，并可直接查看、复制、下载原始源码。
2. 前端从 URL 读取 `assetId`，或用户手动输入 `assetId`。
2. 前端提交 `assetId` 和 `projectContext`。
3. 后端读取 `code_asset.code_content` 完整源码。
4. 后端创建 `adapt_task` 任务记录。
5. 后端调用 LangChain4j Chat Model 生成适配结果。
6. 后端通过 SSE 把结果分块推送给前端。
7. 前端实时展示输出，不使用 mock 假数据。
8. 任务完成后持久化 `output_code` 和状态。

## 2. 技术栈

### 后端

- Java 11
- Spring Boot 2.6.13
- Spring MVC `SseEmitter`
- MyBatis
- MySQL `adapt_task`
- LangChain4j `OpenAiChatModel`
- JWT 登录态

### 前端

- Next.js App Router
- React Client Component
- Next Route Handler 代理 SSE
- Tailwind CSS
- httpOnly Cookie JWT

## 3. 核心接口

### 流式适配

```http
POST /api/v1/agent/adapt/stream
Authorization: Bearer <token>
Accept: text/event-stream
```

请求：

```json
{
  "assetId": 1,
  "projectContext": "目标项目使用 Spring Boot 2.6 + Java 11，请改成 Service 形式。",
  "preferFullCode": true
}
```

SSE 事件：

- `meta`：任务 ID 和资产信息。
- `delta`：增量文本。
- `done`：任务完成。
- `error`：任务失败。

### 查询任务

```http
GET /api/v1/agent/adapt/tasks/{taskId}
```

返回任务输入、输出、状态和错误信息。

## 4. 后端实现链路

涉及代码：

- `agent/adapt/controller/AdaptController.java`
- `agent/adapt/service/AdaptService.java`
- `agent/adapt/service/impl/AdaptServiceImpl.java`
- `agent/adapt/mapper/AdaptMapper.java`
- `resources/mappers/AdaptMapper.xml`
- `agent/adapt/model/dto/AdaptStreamRequest.java`
- `agent/adapt/model/vo/AdaptTaskVO.java`

流程：

```text
POST /api/v1/agent/adapt/stream
  ↓
校验登录态和参数
  ↓
读取完整资产源码
  ↓
插入 adapt_task PENDING
  ↓
返回 SseEmitter
  ↓
异步生成适配结果
  ↓
发送 meta / delta / done 或 error
  ↓
更新 adapt_task 状态和输出
```

## 5. 前端实现链路

涉及代码：

- `src/app/adapt/page.tsx`
- `src/app/api/adapt/stream/route.ts`
- `src/types/index.ts`

流程：

```text
模块三搜索页点击“送去智能适配”或用户手动输入 assetId
  ↓
用户输入 projectContext
  ↓
点击开始适配
  ↓
浏览器请求 /api/adapt/stream
  ↓
Next route 读取 httpOnly cookie 并转发后端 SSE
  ↓
前端解析 SSE event/data
  ↓
delta 事件拼接到代码窗口
  ↓
done 标记完成，error 展示错误
```

## 6. 当前边界

已完成：

- 真实后端适配接口。
- 真实前端适配交互。
- 完整源码作为输入。
- SSE 输出。
- 任务落库。
- 模型不可用时降级输出。

未做：

- 真正模型 token 流式输出。
- 模块三搜索结果一键跳转模块四。
- 适配历史列表。
- 自动保存改写结果为新资产。

## 7. 联调验收清单

1. 上传并处理成功一个资产。
2. 资产状态为 `ONLINE`。
3. `/adapt` 输入该 `assetId`。
4. 输入目标项目上下文。
5. 点击开始适配。
6. 页面出现实时输出。
7. `adapt_task` 新增记录。
8. 成功时 `status=SUCCESS` 且 `output_code` 非空。
9. 模型配置错误时页面展示明确错误或降级输出，不出现 mock 代码。
