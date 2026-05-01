export type NavItem = {
  title: string;
  href: string;
  description: string;
};

export type QuickAction = {
  title: string;
  description: string;
  href: string;
  badge: string;
};

export type AssetTask = {
  id: string;
  name: string;
  language: string;
  owner: string;
  progress: number;
  status: string;
  eta: string;
  summary: string;
  tags: string[];
};

export type SearchResult = {
  id: string;
  assetId: number;
  title: string;
  language: string;
  department: string;
  trust: number;
  reuseCount: number;
  matchReason: string[];
  summary: string;
  code: string;
  tree: string[];
  cautions: string[];
};

export type SearchHistoryItem = {
  query: string;
  lastSearchedAt: string;
};

export type AssetFeedbackSummary = {
  assetId: number;
  likeCount: number;
  reportCount: number;
  reuseCount: number;
  liked: boolean;
  reported: boolean;
  reused?: boolean;
};

export type DashboardMetric = {
  title: string;
  value: string;
  detail: string;
};

export type TrendPoint = {
  name: string;
  reuse: number;
  upload: number;
};

export type DashboardOverview = {
  metrics: DashboardMetric[];
  trendData: TrendPoint[];
  hotAssets: {
    assetId: number;
    assetName: string;
    department: string;
    reuseCount: number;
  }[];
  hotQueries: string[];
  pendingFeedbacks: {
    assetId: number;
    assetName: string;
    reportCount: number;
  }[];
  activeRange?: "7d" | "30d" | "90d";
};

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

export type CodeStructureNode = {
  nodeType: string;
  name: string;
  signature: string | null;
  startLine: number | null;
  endLine: number | null;
  children?: CodeStructureNode[];
};

export type AssetDetail = {
  assetId: number;
  assetName: string;
  language: string;
  department: string;
  sourceType: string;
  filePath: string | null;
  framework: string | null;
  status: string;
  summary: string;
  codeContent: string;
  tags: string[];
  structures: CodeStructureNode[];
  cautions: string[];
};

export type AdaptStreamChunk = {
  id: string;
  text: string;
};

export type AdaptTask = {
  taskId: string;
  assetId: number;
  assetName: string;
  projectContext: string;
  inputCode: string;
  outputCode: string | null;
  status: "PENDING" | "STREAMING" | "SUCCESS" | "FAILED" | "CANCELLED";
  errorMessage: string | null;
  createdAt: string;
  updatedAt: string;
};
