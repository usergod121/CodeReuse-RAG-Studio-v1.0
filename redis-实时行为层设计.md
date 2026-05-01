# Redis 实时行为层设计

## 1. 目标

本次 Redis 只承担实时行为与热点缓存层，不接管源码上传、资产主数据、检索索引或向量数据。

职责：
1. 热门搜索词实时榜
2. 点赞状态与点赞数实时层
3. 复用状态与复用数实时层
4. 看板 overview 范围缓存

MySQL 仍然是最终真相层：
- `search_query_stat`
- `asset_feedback_record`
- `asset_feedback_stat`
- `code_asset`

## 2. Key 设计

### 2.1 `search:hot`
- 数据结构：`ZSET`
- member：搜索词 `query`
- score：搜索次数
- 设计思路：实时热搜榜需要排序与增量计分，ZSet 最合适
- 过期时间：**不设置短 TTL**
- 风险：历史词会持续累积，后续若要更强调“近期热度”，可演进为按天 key
- SQL 同步方案：
  - 搜索时同时写 `search_query_stat`
  - Redis 作为实时优先读取层
  - Redis miss 时回退查 MySQL

### 2.2 `asset:like:count`
- 数据结构：`HASH`
- field：`assetId`
- value：点赞数
- 设计思路：资产点赞数按 ID 定位，不需要排序能力，用 Hash 更轻量
- 过期时间：**不设置短 TTL**
- 风险：Redis 与 MySQL 可能短时不一致
- SQL 同步方案：
  - 接口请求时 Redis 和 MySQL 同步更新
  - 返回值优先使用 Redis 最新计数

### 2.3 `asset:reuse:count`
- 数据结构：`HASH`
- field：`assetId`
- value：复用数
- 设计思路：与点赞一致，按资产 ID 做快速计数
- 过期时间：**不设置短 TTL**
- 风险：同上
- SQL 同步方案：
  - 接口请求时 Redis 和 MySQL 同步更新
  - 返回值优先使用 Redis 最新计数

### 2.4 `asset:like:user:{assetId}`
- 数据结构：`SET`
- member：`userId`
- 设计思路：快速判断某用户是否已点赞，支持 toggle
- 过期时间：**30 天**
- 风险：Redis 过期或丢失后状态缺失
- SQL 同步方案：
  - Redis miss 时可回源 `asset_feedback_record` 重建（当前版本先以接口写入同步为主）

### 2.5 `asset:reuse:user:{assetId}`
- 数据结构：`SET`
- member：`userId`
- 设计思路：快速判断某用户是否已复用，支持 toggle
- 过期时间：**30 天**
- 风险：同上
- SQL 同步方案：
  - Redis miss 时可回源 `asset_feedback_record` 重建

### 2.6 `dashboard:overview:{range}`
- 数据结构：`STRING(JSON)`
- 范围：`7d / 30d / 90d`
- 设计思路：看板 overview 聚合成本高，适合做短缓存
- 过期时间：
  - `7d`：60~90 秒
  - `30d`：120~180 秒
  - `90d`：180~300 秒
- 风险：短时旧数据、缓存雪崩
- 解决：TTL 加随机抖动；点赞/复用后主动删缓存
- SQL 同步方案：
  - Redis miss 时实时查 MySQL 并回填缓存

## 3. 同步 SQL 方案

### 热搜
- 写入时：
  - MySQL：`search_query_stat`
  - Redis：`search:hot`
- 读取时：
  - 先读 Redis
  - miss 再查 MySQL

### 点赞 / 复用
- 写入时：
  - Redis 更新用户状态 Set + 计数 Hash
  - MySQL 同步更新：
    - `asset_feedback_record.feedback_value`
    - `asset_feedback_stat.like_count / reuse_count`
- 读取时：
  - 接口返回最新 Redis 计数与状态
  - MySQL 作为真相层兜底

### 看板
- 读取时：
  - 先读 Redis `dashboard:overview:{range}`
  - miss 则查 MySQL 聚合
  - 写回 Redis
- 失效时：
  - 点赞 / 复用操作成功后删除所有 range 的看板缓存

## 4. 为什么不做更复杂的异步回写

当前阶段选择 Redis + MySQL 同步双写，而不是先写 Redis 再用定时任务大批量回库，原因是：
1. 实现复杂度适中，避免把当前项目改得太重
2. 保证反馈操作后数据库立即一致
3. 仍然保留 Redis 的实时读和热点缓存价值
4. 后续若并发继续提升，再演进为异步回写也更容易

## 5. 风险与兜底

### Redis 宕机
- 热搜：回退查 `search_query_stat`
- 点赞/复用：直接走 MySQL，系统不应整体不可用
- 看板：回退实时查库

### 缓存穿透
- 对资产 ID 先做参数校验
- 不存在资产仍由 MySQL 真相层判断

### 缓存击穿 / 雪崩
- 看板缓存使用短 TTL + 随机抖动
- 行为更新后主动删缓存，缩短脏数据窗口

## 6. 当前边界

- 本次不把上传源码主链路放入 Redis
- 本次不引入复杂定时任务做行为回刷
- 本次不引入分布式锁或 Lua 脚本
- 本次以“实时层 + 真相层”双写为主，优先保证可用与清晰
