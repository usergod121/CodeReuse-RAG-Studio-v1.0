# AI Code Hub - 看板模块接口文档

## 1. 模块说明

看板模块用于把平台真实发生的上传、复用、点赞、举报和热门搜索沉淀成管理可读数据。

当前阶段目标：
1. 不再使用前端 mock 数据。
2. 直接从真实 MySQL 统计在线资产、复用次数、点赞次数。
3. 展示可切换范围的上传/复用趋势（7D / 30D / 90D）。
4. 热门搜索、点赞/复用状态与看板 overview 进入 Redis 实时行为层。
5. 展示热门资产、热门搜索词与平台洞察。

## 2. 核心接口

### 看板概览

```http
GET /api/v1/dashboard/overview?range=7d|30d|90d
Authorization: Bearer <token>
```

返回示例：

```json
{
  "code": 0,
  "message": "success",
  "data": {
    "metrics": [
      { "title": "沉淀资产", "value": "12", "detail": "当前在线可复用代码资产总数" },
      { "title": "累计复用", "value": "31", "detail": "来自用户显式标记复用的累计次数" }
    ],
    "trendData": [
      { "name": "周一", "reuse": 2, "upload": 1 }
    ],
    "hotAssets": [
      { "assetId": 12, "assetName": "OrderRiskRuleEngine.java", "department": "支付平台组", "reuseCount": 8 }
    ],
    "hotQueries": ["订单风控", "SSE 流式"],
    "pendingFeedbacks": [
      { "assetId": 3, "assetName": "LegacyOrderService.java", "reportCount": 2 }
    ]
  }
}
```

## 3. 数据来源

- `code_asset`：在线资产数、上传趋势
- `asset_feedback_stat`：点赞数、复用数、热门资产
- `asset_feedback_record`：复用趋势（`feedback_type='REUSE'`）
- Redis `search:hot`：热门搜索词实时榜
- Redis `dashboard:overview:{range}`：看板短时缓存

## 4. 当前边界

- 本次不做评论系统。
- 本次接入 Redis 实时行为层，但 MySQL 仍是最终真相层。
- 本次不做自动下线审核流，也不再展示举报统计卡片。
