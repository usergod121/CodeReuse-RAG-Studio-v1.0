# AI Code Hub - 模块1：工作台接口文档

## 1. 模块说明

### 1.1 模块名称
工作台 Workbench

### 1.2 模块定位
工作台是用户登录进入系统后的统一首页，用于聚合展示代码资产复用平台的核心状态、快捷入口、任务进度与推荐内容。

模块1中的工作台只承担“聚合展示 + 模块导航”职责，不直接承载完整上传、检索、智能适配、反馈业务主流程。

### 1.3 与产品原型保持一致的约束
根据 `C:\Users\Lenovo\Desktop\项目原型.txt`，模块1工作台的设计必须满足以下约束：

1. 资产上传采用异步处理，上传后立即返回任务 ID。
2. 前端通过短轮询查看任务进度，不阻塞等待后端长任务完成。
3. 混合检索是独立接口，不在工作台首页直接返回完整检索结果。
4. 智能适配采用 SSE 流式接口，不在工作台首页直接输出完整改写结果。
5. 热点统计、推荐资产、热门搜索词优先从 Redis 或聚合结果读取，不在工作台请求里实时重算。
6. 前端在真实接口失败时不能自动回退到 mock 数据冒充真实结果。

---

## 2. 当前前端对接情况

### 2.1 当前真实接入的工作台接口
当前前端工作台页面已经真实接入以下接口：

- `GET /api/v1/workbench/overview`
- `GET /api/v1/workbench/tasks?status=PROCESSING&pageNum=1&pageSize=20`

对应前端调用位置：

- `E:\ai-code-hub\ai_code_hub_front\src\lib\api\modules\workbench.ts`
- `E:\ai-code-hub\ai_code_hub_front\src\app\workbench\workbench-home.tsx`

### 2.2 mock 数据使用约束
当前前端工作台模块没有使用 mock 数据兜底。

工作台页面在 `GET /api/v1/workbench/overview` 调用失败时，直接展示错误态，而不是回退到假数据。

对应位置：

- `E:\ai-code-hub\ai_code_hub_front\src\app\workbench\workbench-home.tsx`

### 2.3 其他模块的 mock 约束
当前项目中 `dashboard`、`assets`、`search` 模块仍保留 `NEXT_PUBLIC_USE_MOCK_DATA` 控制逻辑：

- `E:\ai-code-hub\ai_code_hub_front\src\lib\api\modules\dashboard.ts`
- `E:\ai-code-hub\ai_code_hub_front\src\lib\api\modules\assets.ts`
- `E:\ai-code-hub\ai_code_hub_front\src\lib\api\modules\search.ts`

模块1工作台正式联调时必须遵守：

```text
只要后端已提供真实接口并有返回，前端就必须直接使用真实接口。
不能因为接口不完整或出错而静默回退到 mock 数据。
```

---

## 3. 接口规范

### 3.1 认证方式
工作台接口均基于 JWT 鉴权。

请求头：

```http
Authorization: Bearer <token>
```

### 3.2 通用响应结构
所有非流式接口统一返回：

```json
{
  "code": 0,
  "message": "success",
  "data": {}
}
```

### 3.3 字段说明

| 字段 | 类型 | 必填 | 说明 |
|---|---|---:|---|
| code | integer | 是 | 业务状态码，0 表示成功 |
| message | string | 是 | 响应消息 |
| data | object / array | 是 | 响应数据 |

### 3.4 常见错误码

| code | message | 说明 |
|---:|---|---|
| 0 | success | 成功 |
| 400 | bad request | 参数错误 |
| 401 | unauthorized | 未登录或 token 失效 |
| 403 | forbidden | 无权限 |
| 404 | not found | 资源不存在 |
| 500 | internal server error | 服务端异常 |

---

## 4. 工作台接口总览

| 接口 | 方法 | 说明 | 前端是否已对接 |
|---|---|---|---|
| `/api/v1/workbench/overview` | GET | 获取工作台首页总览数据 | 是 |
| `/api/v1/workbench/tasks` | GET | 获取工作台任务列表 | 是 |
| `/api/v1/workbench/assets/recent` | GET | 获取最近资产列表 | 否，建议保留 |
| `/api/v1/workbench/recommendations` | GET | 获取推荐信息 | 否，建议保留 |
| `/api/v1/workbench/metrics` | GET | 获取工作台指标 | 否，建议保留 |

说明：
当前前端 `workbench-home.tsx` 已经采用 `overview` 聚合接口完成首屏渲染，因此后端优先保证 `/overview` 完整可用；`tasks` 用于处理中任务短轮询。其余拆分接口可作为后续优化、懒加载或局部刷新接口保留。

---

## 5. 接口详情

## 5.1 获取工作台总览

```http
GET /api/v1/workbench/overview
```

### 5.1.1 接口说明
用于工作台首屏加载，一次性返回工作台所需的聚合数据，包括：

- 当前用户信息
- 快捷入口
- 指标卡片
- 最近任务
- 最近资产
- 推荐信息

这是当前前端工作台首页的主接口。

### 5.1.2 请求参数
无

### 5.1.3 响应示例

```json
{
  "code": 0,
  "message": "success",
  "data": {
    "user": {
      "userId": 1001,
      "name": "张三",
      "department": "研发效能平台"
    },
    "quickActions": [
      {
        "key": "upload",
        "title": "上传代码资产",
        "path": "/assets/upload"
      },
      {
        "key": "search",
        "title": "混合检索",
        "path": "/search"
      },
      {
        "key": "adapt",
        "title": "智能适配",
        "path": "/adapt"
      },
      {
        "key": "dashboard",
        "title": "数据看板",
        "path": "/dashboard"
      }
    ],
    "metrics": {
      "assetCount": 2846,
      "myUploadCount": 128,
      "teamReuseCount": 19320,
      "runningTaskCount": 6
    },
    "recentTasks": [
      {
        "taskId": "TASK-2408",
        "taskType": "ASSET_INGEST",
        "assetId": 1024,
        "assetName": "OrderRiskRuleEngine.java",
        "status": "PROCESSING",
        "progress": 82,
        "currentStage": "LLM_SUMMARIZING",
        "currentStageDesc": "AI 总结中",
        "errorMessage": null,
        "createdAt": "2026-04-23T20:15:21",
        "updatedAt": "2026-04-23T20:16:05"
      }
    ],
    "recentAssets": [
      {
        "assetId": 1024,
        "assetName": "HybridCodeSearchService",
        "language": "Java",
        "department": "研发效能平台",
        "status": "ONLINE",
        "summary": "并发执行符号检索与向量检索，合并结果后统一重排。",
        "tags": ["检索", "pgvector", "双路召回"],
        "reuseCount": 183,
        "updatedAt": "2026-04-23T18:20:00"
      }
    ],
    "recommendations": {
      "hotAssets": [
        {
          "assetId": 1024,
          "assetName": "HybridCodeSearchService",
          "language": "Java",
          "reuseCount": 183,
          "summary": "双路召回与重排实现。"
        }
      ],
      "hotQueries": [
        "订单风控",
        "SSE 流式改写",
        "Redis 热点计数"
      ],
      "suggestedActions": [
        {
          "key": "upload",
          "title": "沉淀一个代码资产",
          "path": "/assets/upload"
        }
      ]
    }
  }
}
```

### 5.1.4 data 字段说明

#### user

| 字段 | 类型 | 说明 |
|---|---|---|
| userId | number | 用户 ID |
| name | string | 用户名称 |
| department | string | 所属团队/部门 |

#### quickActions

| 字段 | 类型 | 说明 |
|---|---|---|
| key | string | 操作标识，取值：`upload` / `search` / `adapt` / `dashboard` |
| title | string | 操作标题 |
| path | string | 前端跳转路径 |

#### metrics

| 字段 | 类型 | 说明 |
|---|---|---|
| assetCount | number | 平台累计资产数 |
| myUploadCount | number | 当前用户累计上传数 |
| teamReuseCount | number | 团队累计复用次数 |
| runningTaskCount | number | 当前运行中任务数 |

#### recentTasks

| 字段 | 类型 | 说明 |
|---|---|---|
| taskId | string | 任务 ID |
| taskType | string | 任务类型 |
| assetId | number | 关联资产 ID |
| assetName | string | 资产名称 |
| status | string | 任务状态 |
| progress | number | 当前进度，0-100 |
| currentStage | string | 当前处理阶段编码 |
| currentStageDesc | string | 当前处理阶段中文说明 |
| errorMessage | string \| null | 错误信息 |
| createdAt | string | 创建时间 |
| updatedAt | string | 更新时间 |

#### recentAssets

| 字段 | 类型 | 说明 |
|---|---|---|
| assetId | number | 资产 ID |
| assetName | string | 资产名称 |
| language | string | 代码语言 |
| department | string | 所属部门/团队 |
| status | string | 资产状态 |
| summary | string | 资产摘要 |
| tags | string[] | 标签列表 |
| reuseCount | number | 复用次数 |
| updatedAt | string | 更新时间 |

#### recommendations

| 字段 | 类型 | 说明 |
|---|---|---|
| hotAssets | array | 热门资产 |
| hotQueries | string[] | 热门搜索词 |
| suggestedActions | array | 推荐操作入口 |

---

## 5.2 获取任务列表

```http
GET /api/v1/workbench/tasks
```

### 5.2.1 接口说明
返回当前用户最近的任务列表，主要用于：

- 工作台任务区域展示
- 上传后状态轮询
- 处理中任务刷新

当前前端已使用：

```http
GET /api/v1/workbench/tasks?status=PROCESSING&pageNum=1&pageSize=20
```

### 5.2.2 Query 参数

| 参数 | 类型 | 必填 | 默认值 | 说明 |
|---|---|---:|---|---|
| pageNum | integer | 否 | 1 | 页码 |
| pageSize | integer | 否 | 10 | 每页数量 |
| status | string | 否 | - | 按任务状态筛选 |
| taskType | string | 否 | - | 按任务类型筛选 |

### 5.2.3 响应示例

```json
{
  "code": 0,
  "message": "success",
  "data": {
    "list": [
      {
        "taskId": "TASK-2408",
        "taskType": "ASSET_INGEST",
        "assetId": 1024,
        "assetName": "OrderRiskRuleEngine.java",
        "status": "PROCESSING",
        "progress": 82,
        "currentStage": "VECTORIZING",
        "currentStageDesc": "向量化中",
        "errorMessage": null,
        "createdAt": "2026-04-23T20:15:21",
        "updatedAt": "2026-04-23T20:16:05"
      }
    ],
    "total": 1,
    "pageNum": 1,
    "pageSize": 10
  }
}
```

### 5.2.4 任务状态枚举

| 状态 | 说明 |
|---|---|
| PENDING | 等待处理 |
| PROCESSING | 处理中 |
| SUCCESS | 成功 |
| FAILED | 失败 |
| CANCELLED | 已取消 |

### 5.2.5 任务类型枚举

| 类型 | 说明 |
|---|---|
| ASSET_INGEST | 代码资产上传解析 |
| ASSET_REPARSE | 代码资产重新解析 |
| VECTOR_REINDEX | 向量重建索引 |

### 5.2.6 处理阶段枚举

| 阶段 | 说明 |
|---|---|
| SUBMITTED | 已提交 |
| AST_PARSING | AST 解析中 |
| LLM_SUMMARIZING | AI 总结中 |
| VECTORIZING | 向量化中 |
| PERSISTING | 入库中 |
| COMPLETED | 已完成 |
| FAILED | 失败 |

---

## 5.3 获取最近资产

```http
GET /api/v1/workbench/assets/recent
```

### 5.3.1 接口说明
返回最近上传、最近访问或最近复用的代码资产，用于工作台轻量展示。

当前前端首页主流程未直接调用该接口，而是通过 `/api/v1/workbench/overview` 聚合返回 `recentAssets`。该接口建议作为后续局部刷新或拆分加载接口保留。

### 5.3.2 Query 参数

| 参数 | 类型 | 必填 | 默认值 | 说明 |
|---|---|---:|---|---|
| type | string | 否 | UPLOADED | 资产来源类型 |
| limit | integer | 否 | 6 | 返回条数 |

### 5.3.3 type 枚举

| 类型 | 说明 |
|---|---|
| UPLOADED | 最近上传 |
| VISITED | 最近访问 |
| REUSED | 最近复用 |

---

## 5.4 获取推荐信息

```http
GET /api/v1/workbench/recommendations
```

### 5.4.1 接口说明
返回工作台推荐内容，包括：

- 热门资产
- 热门搜索词
- 推荐入口

当前前端首页主流程未直接调用该接口，而是通过 `/api/v1/workbench/overview` 聚合返回 `recommendations`。该接口建议作为后续局部刷新或缓存预热接口保留。

---

## 5.5 获取工作台统计指标

```http
GET /api/v1/workbench/metrics
```

### 5.5.1 接口说明
返回工作台顶部或中部的轻量指标卡片数据。

当前前端首页主流程未直接调用该接口，而是通过 `/api/v1/workbench/overview` 聚合返回 `metrics`。该接口建议作为后续局部刷新接口保留。

---

## 6. 与其他模块接口的关系

### 6.1 资产上传接口

```http
POST /api/v1/assets/upload
```

工作台只提供上传入口。真正上传逻辑由上传模块完成。

上传成功后建议返回：

```json
{
  "code": 0,
  "message": "success",
  "data": {
    "taskId": "TASK-2408"
  }
}
```

### 6.2 单任务查询接口

```http
GET /api/v1/assets/tasks/{taskId}
```

用于单个任务状态追踪。工作台 `/workbench/tasks` 是任务列表聚合接口。

### 6.3 混合检索接口

```http
POST /api/v1/search/hybrid
```

工作台只提供入口，不承担完整检索结果展示。

### 6.4 智能适配接口

```http
POST /api/v1/agent/adapt/stream
```

该接口为 SSE 流式输出接口。工作台只展示入口或轻量状态，不直接承担完整适配输出。

### 6.5 数据反馈接口

```http
POST /api/v1/assets/{assetId}/vote
```

工作台可以展示热度、复用次数等聚合信息，但复杂反馈行为应放在资产详情页或数据看板模块。

---

## 7. 前端调用策略

### 7.1 首屏加载流程

```text
进入工作台
  ↓
调用 /api/v1/workbench/overview
  ↓
渲染用户信息、快捷入口、指标、最近任务、最近资产、推荐信息
  ↓
如果存在 PROCESSING 任务，则启动短轮询
```

### 7.2 短轮询策略
仅当存在处理中任务时轮询。

建议轮询频率：

- 3 秒 ~ 5 秒一次

推荐轮询接口：

```http
GET /api/v1/workbench/tasks?status=PROCESSING&pageNum=1&pageSize=20
```

停止条件：

- 不再存在 `PENDING`
- 不再存在 `PROCESSING`

### 7.3 数据刷新策略

| 数据 | 刷新方式 |
|---|---|
| 总览数据 | 首次进入加载 |
| 任务状态 | 有处理中任务时短轮询 |
| 指标卡片 | 可定时刷新或手动刷新 |
| 推荐信息 | 低频刷新 |
| 最近资产 | 上传任务完成后刷新 |

---

## 8. 后端实现建议

### 8.1 工作台接口不要做重计算
工作台接口应尽量读取聚合结果，不要在每次请求时执行高成本统计。

推荐数据来源：

- SQL 元数据表：资产、任务、用户、标签、反馈统计等结构化数据
- ES：检索模块使用的代码全文、类名、方法名、标签、摘要倒排索引；工作台不直接查询 ES，只读取搜索统计或推荐结果
- 向量数据库：检索模块使用的语义向量；工作台不做实时向量召回
- Redis 热点缓存：热门资产、热门搜索词、点赞浏览等高频数据
- 聚合统计表：看板和工作台指标
- 当前用户任务表：最近任务和运行中任务

### 8.2 推荐缓存建议
可参考 Redis Key：

```text
workbench:recommendations:global
workbench:recommendations:department:{departmentId}
workbench:metrics:user:{userId}
workbench:metrics:department:{departmentId}
```

TTL 建议：

| 数据 | TTL |
|---|---|
| 推荐资产 | 5 分钟 |
| 热门搜索词 | 5 分钟 |
| 用户指标 | 1 分钟 |
| 团队指标 | 3 分钟 |

### 8.3 任务进度来源
任务进度建议与原型中定义的异步流水线保持一致：

```text
上传代码
  ↓
返回 taskId
  ↓
JavaParser AST 解析
  ↓
拆分结构树和方法级代码片段
  ↓
AI 总结、标签、注意事项
  ↓
Embedding 向量化
  ↓
写入 SQL 元数据、ES 倒排索引、向量数据库
  ↓
任务完成，资产可检索
```

建议进度映射：

| 阶段 | progress |
|---|---:|
| SUBMITTED | 5 |
| AST_PARSING | 25 |
| LLM_SUMMARIZING | 55 |
| VECTORIZING | 80 |
| PERSISTING | 95 |
| COMPLETED | 100 |

---

## 9. 前端类型定义建议

当前前端工作台类型定义如下，后端返回结构应与其保持一致：

```ts
export type WorkbenchUser = {
  userId: number;
  name: string;
  department: string;
};

export type WorkbenchAction = {
  key: "upload" | "search" | "adapt" | "dashboard";
  title: string;
  path: string;
};

export type WorkbenchMetrics = {
  assetCount: number;
  myUploadCount: number;
  teamReuseCount: number;
  runningTaskCount: number;
};

export type WorkbenchTask = {
  taskId: string;
  taskType: "ASSET_INGEST" | "ASSET_REPARSE" | "VECTOR_REINDEX";
  assetId?: number;
  assetName: string;
  status: "PENDING" | "PROCESSING" | "SUCCESS" | "FAILED" | "CANCELLED";
  progress: number;
  currentStage:
    | "SUBMITTED"
    | "AST_PARSING"
    | "LLM_SUMMARIZING"
    | "VECTORIZING"
    | "PERSISTING"
    | "COMPLETED"
    | "FAILED";
  currentStageDesc: string;
  errorMessage: string | null;
  createdAt: string;
  updatedAt: string;
};

export type WorkbenchAsset = {
  assetId: number;
  assetName: string;
  language: string;
  department: string;
  status: "DRAFT" | "PROCESSING" | "ONLINE" | "OFFLINE" | "REJECTED" | "FAILED";
  summary: string;
  tags: string[];
  reuseCount: number;
  updatedAt: string;
};

export type WorkbenchHotAsset = {
  assetId: number;
  assetName: string;
  language: string;
  reuseCount: number;
  summary?: string;
};

export type WorkbenchRecommendations = {
  hotAssets: WorkbenchHotAsset[];
  hotQueries: string[];
  suggestedActions?: WorkbenchAction[];
};

export type WorkbenchOverview = {
  user: WorkbenchUser;
  quickActions: WorkbenchAction[];
  metrics: WorkbenchMetrics;
  recentTasks: WorkbenchTask[];
  recentAssets: WorkbenchAsset[];
  recommendations: WorkbenchRecommendations;
};
```

---

## 10. 模块边界说明

### 10.1 工作台应该做什么

- 展示登录后的首页聚合信息
- 展示最近任务
- 展示最近资产
- 展示推荐内容
- 展示轻量指标
- 提供上传、搜索、适配、看板入口
- 对处理中任务执行短轮询

### 10.2 工作台不应该做什么

- 不直接解析代码
- 不直接承担完整混合检索结果展示
- 不直接承担完整智能适配输出
- 不展示完整代码详情
- 不实时统计全量数据
- 不在真实接口失败时自动回退到 mock 数据

---

## 11. 正式环境 mock 数据约束

正式环境建议：

```text
NEXT_PUBLIC_USE_MOCK_DATA=false
```

约束规则：

- 开发环境：可手动开启 mock
- 测试环境：默认关闭 mock
- 生产环境：强制关闭 mock
- 只要后端真实接口已提供并可返回，前端就必须直接使用真实接口
- 如果真实接口失败，前端应明确展示错误状态，而不是继续展示假数据
