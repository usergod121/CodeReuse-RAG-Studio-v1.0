# 项目 SQL 表说明

本文基于 `project-full-schema.sql`，说明每一张表在项目里的作用、主要记录内容，以及它与模块的关系。

## 1. `sys_user` — 系统用户表

**作用**
- 存储平台登录用户。
- 给 JWT 登录注册、用户身份识别提供基础数据。

**主要记录什么**
- 用户名、邮箱、密码哈希、昵称、启用状态。
- 账号创建时间、更新时间。

**项目里怎么用**
- 登录/注册。
- 其他业务表通过 `user_id` 或 `created_by` 关联到具体用户。

**关键字段**
- `id`：用户主键。
- `username` / `email`：唯一身份信息。
- `password_hash`：密码哈希。
- `status`：账号状态。

---

## 2. `code_asset` — 代码资产主表

**作用**
- 这是整套系统最核心的业务主表。
- 每上传一份代码资产，都会在这里有一条记录。

**主要记录什么**
- 资产名称、语言、部门、来源类型。
- 原始完整源码 `code_content`。
- AI/系统生成的摘要 `summary`。
- 框架、原始文件路径。
- 当前处理状态，如 `PROCESSING`、`ONLINE`、`FAILED`。

**项目里怎么用**
- 模块 2：上传后先落主表。
- 模块 3：搜索结果最终会回到资产级别，读取这里的基础信息。
- 模块 4：适配时通过 `assetId` 读取完整源码。
- 工作台、看板、资产详情页都依赖这张表。

**关键字段**
- `id`：资产 ID。
- `code_content`：完整源码。
- `summary`：资产摘要。
- `status`：资产状态。
- `created_by`：上传人。

---

## 3. `code_asset_tag` — 代码资产标签表

**作用**
- 给资产挂标签。

**主要记录什么**
- 某个资产对应哪些标签，比如框架类、业务类、复用类标签。

**项目里怎么用**
- 工作台展示资产标签。
- 模块 3 搜索筛选条件可按标签过滤。
- 搜索结果可展示标签命中信息。

**关键字段**
- `asset_id`：所属资产。
- `tag_name`：标签名。

**补充说明**
- `(asset_id, tag_name)` 做了唯一约束，避免同一资产重复写同一个标签。

---

## 4. `code_asset_structure` — 代码资产结构树表

**作用**
- 保存代码结构树元数据。
- 结构通常来自 AST/解析结果，比如类、方法、字段层级。

**主要记录什么**
- 节点路径。
- 节点层级。
- 节点类型，如 `CLASS`、`METHOD`、`FIELD`、`INTERFACE`。
- 展示顺序。

**项目里怎么用**
- 模块 3 搜索结果右侧的结构树展示。
- 资产详情查看代码结构。
- 帮助用户理解资产内部有哪些类和方法。

**关键字段**
- `asset_id`：所属资产。
- `node_path`：结构路径。
- `node_level`：层级。
- `node_type`：节点类型。
- `display_order`：展示顺序。

**补充说明**
- 这张表不是存全文代码，也不是用来做全文检索。
- 全文/片段检索主要还是 ES 和向量库承担。

---

## 5. `code_asset_caution` — 代码资产注意事项表

**作用**
- 保存某个资产的使用注意事项。

**主要记录什么**
- 比如依赖前提、适配限制、潜在风险、使用提醒。

**项目里怎么用**
- 模块 3 搜索详情里展示 `cautions`。
- 资产详情展示注意事项。
- 模块 4 适配前也可作为上下文辅助用户理解。

**关键字段**
- `asset_id`：所属资产。
- `caution_text`：注意事项内容。
- `display_order`：展示顺序。

---

## 6. `asset_ingest_task` — 资产解析任务表

**作用**
- 记录上传后的异步处理任务。
- 反映一份资产从上传到可搜索之间的流水线状态。

**主要记录什么**
- 任务 ID、任务类型、关联资产。
- 当前状态、当前阶段、进度、错误信息。
- 阶段摘要信息。

**项目里怎么用**
- 模块 2 上传后会创建任务。
- 工作台 recentTasks、任务轮询状态、失败原因展示都依赖它。
- 也能支撑后续重解析、重建向量、重建索引。

**关键字段**
- `task_id`：任务业务 ID。
- `task_type`：如 `ASSET_INGEST`、`ASSET_REPARSE`、`VECTOR_REINDEX`。
- `status`：任务状态。
- `progress`：进度百分比。
- `current_stage` / `current_stage_desc`：当前处理阶段。
- `error_message`：失败原因。

---

## 7. `asset_feedback_stat` — 资产反馈统计表

**作用**
- 存放资产维度的聚合统计。

**主要记录什么**
- 点赞数、点踩数、复用数、浏览数、举报数。

**项目里怎么用**
- 工作台 recentAssets 的复用数。
- 热门资产排序。
- 看板统计。
- 搜索结果里展示 `reuseCount`。

**关键字段**
- `asset_id`：所属资产。
- `like_count` / `dislike_count` / `reuse_count` / `view_count` / `report_count`：各类统计值。

**补充说明**
- 这是一张“汇总表”，方便直接查统计结果，不必每次都扫明细表。

---

## 8. `asset_feedback_record` — 资产反馈明细表

**作用**
- 记录用户对资产的具体反馈行为。

**主要记录什么**
- 哪个用户，对哪个资产，做了什么反馈，例如点赞、点踩、举报。

**项目里怎么用**
- `POST /api/v1/assets/{assetId}/vote` 这类接口会写入这里。
- 防止同一用户对同一资产重复做同类反馈。
- 再由明细回刷到 `asset_feedback_stat` 聚合表。

**关键字段**
- `asset_id`：反馈的资产。
- `user_id`：反馈用户。
- `feedback_type`：`LIKE` / `DISLIKE` / `REPORT`。
- `feedback_value`：当前设计里 1 表示有效。

**补充说明**
- `(asset_id, user_id, feedback_type)` 唯一约束，避免重复反馈。

---

## 9. `search_query_stat` — 搜索查询统计表

**作用**
- 聚合统计“某个搜索词被搜了多少次”。

**主要记录什么**
- 搜索词文本。
- 累计搜索次数。
- 所属部门维度。

**项目里怎么用**
- 热门搜索词。
- 搜索趋势看板。
- 可以按部门看不同团队关注什么查询。

**关键字段**
- `query_text`：搜索词。
- `query_count`：累计次数。
- `department`：部门维度。

**补充说明**
- 当前搜索接口在执行时会对这个表做 upsert 统计。

---

## 10. `user_search_history` — 用户搜索历史表

**作用**
- 记录每个用户搜过什么。

**主要记录什么**
- 用户 ID。
- 搜索词。
- 搜索时间。

**项目里怎么用**
- 用户个人搜索历史。
- 未来做个性化推荐、最近搜索、搜索偏好分析时可直接用。

**关键字段**
- `user_id`：搜索用户。
- `query_text`：搜索内容。
- `created_at`：搜索时间。

---

## 11. `search_result_click` — 搜索结果点击表

**作用**
- 记录用户在一次搜索后点击了哪个结果。

**主要记录什么**
- 用户是谁。
- 搜索词是什么。
- 点击了哪个资产。
- 点击时它在第几名。

**项目里怎么用**
- 模块 3 点击结果后写入该表。
- 后续可用于点击率分析、排序优化、热门结果统计。
- 也是检索系统做重排优化的重要行为数据来源。

**关键字段**
- `user_id`：点击用户。
- `query_text`：搜索词快照。
- `asset_id`：被点击资产。
- `rank_no`：点击时排名。

---

## 12. `adapt_task` — 智能适配任务表

**作用**
- 记录模块 4 的代码适配任务。

**主要记录什么**
- 任务 ID。
- 源资产 ID。
- 发起用户。
- 用户输入的项目上下文。
- 输入源码快照。
- 输出结果代码。
- 任务状态与错误信息。

**项目里怎么用**
- 模块 4 `/api/v1/agent/adapt/stream` 创建和更新任务。
- SSE 过程中状态会从 `PENDING` 到 `STREAMING` 再到 `SUCCESS` 或 `FAILED`。
- 后续查询任务详情也依赖这张表。

**关键字段**
- `task_id`：适配任务业务 ID。
- `asset_id`：被适配的源资产。
- `project_context`：用户给的目标项目上下文。
- `input_code`：输入源码快照。
- `output_code`：适配结果。
- `status`：任务状态。

---

## 13. `workbench_action_config` — 工作台快捷入口配置表

**作用**
- 配置工作台首页有哪些快捷入口。

**主要记录什么**
- 入口 key、标题、跳转路径、启停状态、排序。

**项目里怎么用**
- 工作台 quickActions 可配置化，不需要把入口死写在后端或前端逻辑里。

**关键字段**
- `action_key`：如 `upload`、`search`、`adapt`、`dashboard`。
- `title`：显示标题。
- `path`：前端路由。
- `is_enabled`：是否启用。
- `sort_no`：排序号。

---

## 14. `dashboard_daily_stat` — 每日看板统计表

**作用**
- 存放按天、按部门聚合后的看板数据。

**主要记录什么**
- 某一天某部门的累计资产数、上传数、复用数、点赞数、活跃团队数、节省工时。

**项目里怎么用**
- Dashboard 趋势图。
- 部门维度统计报表。
- 复用增长、价值沉淀、节省工时等展示。

**关键字段**
- `stat_date`：统计日期。
- `department`：部门维度。
- `asset_count`：累计资产数。
- `upload_count`：当日上传数。
- `reuse_count`：当日复用数。
- `saved_hours`：节省工时。

---

# 按模块快速理解

## 登录注册
- `sys_user`

## 模块 2：上传与沉淀
- `code_asset`
- `code_asset_tag`
- `code_asset_structure`
- `code_asset_caution`
- `asset_ingest_task`

## 模块 3：搜索
- `search_query_stat`
- `user_search_history`
- `search_result_click`
- 同时会读取 `code_asset`、`code_asset_tag`、`code_asset_structure`、`code_asset_caution`、`asset_feedback_stat`

## 模块 4：智能适配
- `adapt_task`
- 同时通过 `code_asset` 按 `assetId` 读取完整源码

## 反馈与看板
- `asset_feedback_stat`
- `asset_feedback_record`
- `dashboard_daily_stat`
- `workbench_action_config`

---

# 一句话总览

如果只抓主线，可以这样理解：
- `code_asset` 是“代码资产本体”。
- `asset_ingest_task` 是“上传后的处理流水线记录”。
- `search_*` 三张表是“搜索行为数据”。
- `adapt_task` 是“AI 改写任务记录”。
- `asset_feedback_*` 和 `dashboard_daily_stat` 是“运营统计和看板数据”。
