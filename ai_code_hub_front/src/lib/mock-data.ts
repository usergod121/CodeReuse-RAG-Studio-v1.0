import type { AssetTask, DashboardMetric, NavItem, QuickAction, SearchResult, TrendPoint } from "@/types";

export const navItems: NavItem[] = [
  { title: "工作台", href: "/", description: "团队代码资产智能入口" },
  { title: "资产上传", href: "/assets/upload", description: "解析、总结与入库" },
  { title: "混合检索", href: "/search", description: "用自然语言查找团队代码资产" },
  { title: "智能适配", href: "/adapt", description: "将旧代码改写到新项目" },
  { title: "效能看板", href: "/dashboard", description: "复用数据与反馈闭环" },
];

export const quickActions: QuickAction[] = [
  { title: "上传代码资产", description: "提交可复用代码，生成说明并沉淀到资产库。", href: "/assets/upload", badge: "Upload" },
  { title: "用白话找代码", description: "输入开发需求，快速找到相关代码资产。", href: "/search", badge: "Search" },
  { title: "AI 改写适配", description: "把已有实现改写成更适合当前项目的代码。", href: "/adapt", badge: "Adapt" },
  { title: "查看复用收益", description: "了解团队资产复用、热门内容和反馈情况。", href: "/dashboard", badge: "Insight" },
];

export const assetTasks: AssetTask[] = [
  {
    id: "TASK-2408",
    name: "OrderRiskRuleEngine.java",
    language: "Java 21",
    owner: "支付平台组",
    progress: 82,
    status: "AI 总结与向量化中",
    eta: "约 34 秒",
    summary: "用于订单风控规则编排，包含黑名单、额度、设备指纹与策略降级逻辑。",
    tags: ["风控", "策略模式", "虚拟线程", "高并发"],
  },
  {
    id: "TASK-2399",
    name: "RedisHotCounter.kt",
    language: "Kotlin",
    owner: "基础架构组",
    progress: 100,
    status: "已入库",
    eta: "完成",
    summary: "热点计数先写 Redis，低峰期批量同步数据库，避免锁竞争。",
    tags: ["Redis", "计数", "定时同步"],
  },
];

export const searchResults: SearchResult[] = [
  {
    id: "ASSET-1024",
    assetId: 1024,
    title: "HybridCodeSearchService",
    language: "Java",
    department: "研发效能平台",
    trust: 96,
    reuseCount: 183,
    matchReason: ["命中：自然语言“白话搜代码”", "符号：SearchService / Embedding", "标签：pgvector、双路召回"],
    summary: "并发执行符号检索与向量检索，合并结果后根据可信度、复用次数和上下文相似度重排。",
    code: `public List<CodeAsset> hybridSearch(SearchIntent intent) {\n    var symbolFuture = executor.submit(() -> symbolIndex.match(intent));\n    var semanticFuture = executor.submit(() -> vectorStore.similarity(intent));\n    return reranker.merge(symbolFuture.get(), semanticFuture.get());\n}`,
    tree: ["HybridCodeSearchService", "├─ symbolIndex.match", "├─ vectorStore.similarity", "└─ reranker.merge"],
    cautions: ["重排权重需要按业务场景调参", "向量召回应限制 TopK，避免无效 Token 成本"],
  },
  {
    id: "ASSET-0891",
    assetId: 891,
    title: "StreamingAdaptAgent",
    language: "Java",
    department: "AI 工程组",
    trust: 93,
    reuseCount: 147,
    matchReason: ["命中：SSE 流式改写", "符号：StreamingChatLanguageModel", "标签：LangChain4j"],
    summary: "将代码片段、项目规范和依赖上下文组装为 Prompt，并通过 SSE 将模型输出逐字符推送到前端。",
    code: `model.generate(prompt, token -> {\n    emitter.send(SseEmitter.event().data(token));\n});`,
    tree: ["StreamingAdaptAgent", "├─ promptBuilder", "├─ streamingModel", "└─ sseEmitter"],
    cautions: ["需要处理客户端断连", "敏感代码进入模型前要做脱敏策略"],
  },
];

export const metrics: DashboardMetric[] = [
  { title: "沉淀资产", value: "2,846", detail: "本月新增 428 个可复用片段" },
  { title: "累计复用", value: "19,320", detail: "近 7 天复用 1,204 次" },
  { title: "节省工时", value: "4,680h", detail: "按平均开发耗时估算" },
  { title: "活跃团队", value: "37", detail: "支付、物流、会员增长最活跃" },
];

export const trendData: TrendPoint[] = [
  { name: "周一", reuse: 240, upload: 56 },
  { name: "周二", reuse: 310, upload: 72 },
  { name: "周三", reuse: 420, upload: 81 },
  { name: "周四", reuse: 386, upload: 64 },
  { name: "周五", reuse: 520, upload: 98 },
  { name: "周六", reuse: 290, upload: 34 },
  { name: "周日", reuse: 335, upload: 45 },
];

export const generatedCode = `@Service\npublic class OrderRiskAdapter {\n    private final RiskRuleRegistry registry;\n\n    public RiskDecision evaluate(OrderContext context) {\n        return registry.enabledRules().stream()\n            .map(rule -> rule.inspect(context))\n            .filter(RiskSignal::isBlocking)\n            .findFirst()\n            .map(RiskDecision::reject)\n            .orElseGet(RiskDecision::approve);\n    }\n}`;
