# AI Code Hub

企业内部代码资产复用平台，聚焦 4 条主线能力：

- 代码资产上传与异步沉淀
- 混合检索（关键词 / 结构 / 语义）
- AI 智能适配与流式输出
- 热搜、点赞、复用、看板等行为闭环

## 项目结构

```text
ai-code-hub/
├── ai-code-hub-backend/      # Spring Boot 后端
├── ai_code_hub_front/        # Next.js 前端
├── project-full-schema.sql   # MySQL 建表 SQL
├── docker-compose.yml        # Elasticsearch / pgvector 容器
├── module1-workbench-api.md
├── module2-asset-upload-api.md
├── module2-asset-ingestion-summary.md
├── module3-search-api.md
├── module3-search-summary.md
├── module4-adapt-api.md
├── module4-adapt-summary.md
├── module5-dashboard-api.md
└── redis-实时行为层设计.md
```

## 当前能力

### 模块 1：工作台
- 展示资产数、复用数、运行中任务、热门搜索词
- 热门搜索优先读 Redis 实时榜

### 模块 2：资产上传
- 上传代码后立即返回 `taskId`
- 后端异步完成解析、总结、向量化、索引
- 前端通过轮询查询任务进度

### 模块 3：混合检索
- 支持自然语言搜索
- 支持语言 / 部门 / 标签筛选
- 支持查看源码、点赞、复用、跳转 AI 适配
- 搜索词会进入 Redis 热搜榜

### 模块 4：智能适配
- 基于 `assetId` + 项目上下文做代码改写
- 通过 SSE 流式返回生成结果

### 模块 5：效能看板
- 支持 7D / 30D / 90D 范围切换
- 展示上传 / 复用趋势、热门资产、热门搜索词
- 看板 overview 使用 Redis 短时缓存

## 技术栈

### 后端
- Java 11
- Spring Boot 2.6.13
- MyBatis
- MySQL
- PostgreSQL + pgvector
- Elasticsearch 8
- Redis
- LangChain4j

### 前端
- Next.js App Router
- React
- Tailwind CSS

## 本地运行

### 1. 启动依赖服务
启动 Elasticsearch 与 pgvector：

```bash
docker compose up -d
```

如果你本地使用 Redis，请确保 Redis 运行在默认端口 `6379`，或按配置文件自定义。

### 2. 初始化数据库
- 执行 `project-full-schema.sql`
- 准备 MySQL 数据库 `ai_code_hub`

### 3. 准备后端配置
不要直接提交你自己的 `application.properties`。

请复制：

```text
ai-code-hub-backend/src/main/resources/application.example.properties
```

为：

```text
ai-code-hub-backend/src/main/resources/application.properties
```

然后填写你自己的：
- MySQL 密码
- JWT secret
- pgvector 密码
- Redis 配置
- 大模型 API key（如需）

### 4. 启动后端

```bash
mvn -f E:/ai-code-hub/ai-code-hub-backend/pom.xml spring-boot:run
```

默认端口：

```text
http://127.0.0.1:8123
```

### 5. 启动前端

```bash
npm --prefix E:/ai-code-hub/ai_code_hub_front install
npm --prefix E:/ai-code-hub/ai_code_hub_front run dev
```

默认端口：

```text
http://localhost:3000
```

## 配置说明

本仓库只提交：
- `application.example.properties`

本地私有配置文件：
- `application.properties`

已加入 `.gitignore`，避免把数据库密码、JWT secret、本地 API key 直接提交到 GitHub。

## 文档索引

- `module1-workbench-api.md`：工作台接口文档
- `module2-asset-upload-api.md`：上传接口文档
- `module2-asset-ingestion-summary.md`：上传实现总结
- `module3-search-api.md`：检索接口文档
- `module3-search-summary.md`：检索实现总结
- `module4-adapt-api.md`：适配接口文档
- `module4-adapt-summary.md`：适配实现总结
- `module5-dashboard-api.md`：看板接口文档
- `redis-实时行为层设计.md`：Redis key、TTL、同步方案设计
- `sql表说明.md`：SQL 表用途说明

## 当前边界

- Redis 当前主要承载热搜、点赞/复用状态与计数、看板缓存
- MySQL 仍是最终真相层
- 上传源码主链路不经过 Redis
- 举报功能当前前端已下线，不再参与主看板统计

## 建议上传 GitHub 前检查

- 确认 `application.properties` 未被提交
- 确认 API key / 密码 / JWT secret 不在暂存区
- 确认 `.next/`、`target/`、`node_modules/`、日志文件未被提交
