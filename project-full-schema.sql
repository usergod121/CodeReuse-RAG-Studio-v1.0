-- AI Code Hub 全量核心建表 SQL（当前项目阶段）
-- 依据来源：
-- 1. C:\Users\Lenovo\Desktop\项目原型.txt
-- 2. 前端页面与类型定义（workbench/upload/search/adapt/dashboard/auth）
-- 3. 当前后端 JWT + 用户认证实现
--
-- 说明：
-- 1. 本 SQL 按当前项目“模块1工作台 + 上传/搜索/适配/反馈/看板 + 登录注册”所需最小可用核心表设计
-- 2. 与当前前端字段命名和产品思路保持一致
-- 3. 只保留当前阶段真正需要的表，不额外引入部门、角色、权限等复杂 RBAC 设计

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- =========================
-- 1. 用户表（已用于 JWT 登录注册）
-- =========================
CREATE TABLE IF NOT EXISTS sys_user (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  username VARCHAR(64) NOT NULL COMMENT '用户名',
  email VARCHAR(128) NOT NULL COMMENT '邮箱',
  password_hash VARCHAR(255) NOT NULL COMMENT '密码哈希',
  nickname VARCHAR(64) NOT NULL COMMENT '昵称',
  status TINYINT NOT NULL DEFAULT 1 COMMENT '状态：1启用 0禁用',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_sys_user_username (username),
  UNIQUE KEY uk_sys_user_email (email),
  KEY idx_sys_user_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统用户表';

-- =========================
-- 2. 代码资产主表
-- 用于：工作台最近资产、资产统计、搜索结果、适配输入、看板数据
-- =========================
CREATE TABLE IF NOT EXISTS code_asset (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '资产ID',
  asset_name VARCHAR(128) NOT NULL COMMENT '资产名称',
  language VARCHAR(32) NOT NULL COMMENT '代码语言',
  department VARCHAR(64) NOT NULL DEFAULT '' COMMENT '所属团队/部门',
  source_type VARCHAR(32) NOT NULL DEFAULT 'MANUAL_UPLOAD' COMMENT '来源类型：MANUAL_UPLOAD/GIT_IMPORT/API_IMPORT',
  code_content MEDIUMTEXT COMMENT '原始代码内容',
  summary TEXT NOT NULL COMMENT '代码摘要/中文说明',
  framework VARCHAR(64) DEFAULT NULL COMMENT '框架信息，如 Spring Boot',
  file_path VARCHAR(255) DEFAULT NULL COMMENT '原始文件路径',
  status VARCHAR(32) NOT NULL DEFAULT 'PROCESSING' COMMENT '状态：DRAFT/PROCESSING/ONLINE/OFFLINE/REJECTED/FAILED',
  created_by BIGINT NOT NULL COMMENT '创建人',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  KEY idx_code_asset_created_by (created_by),
  KEY idx_code_asset_status (status),
  KEY idx_code_asset_language (language),
  KEY idx_code_asset_department (department),
  KEY idx_code_asset_updated_at (updated_at),
  CONSTRAINT fk_code_asset_created_by FOREIGN KEY (created_by) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='代码资产主表';

-- =========================
-- 3. 代码资产标签表
-- 用于：工作台 recentAssets.tags、搜索筛选标签、搜索匹配标签
-- =========================
CREATE TABLE IF NOT EXISTS code_asset_tag (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  asset_id BIGINT NOT NULL COMMENT '资产ID',
  tag_name VARCHAR(64) NOT NULL COMMENT '标签名',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_code_asset_tag_asset_id_tag_name (asset_id, tag_name),
  KEY idx_code_asset_tag_tag_name (tag_name),
  CONSTRAINT fk_code_asset_tag_asset_id FOREIGN KEY (asset_id) REFERENCES code_asset(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='代码资产标签表';

-- =========================
-- 4. 代码资产结构树表
-- 用于：搜索结果里的 tree 展示，也为 JavaParser 解析后的类/方法/字段结构提供 SQL 元数据
-- 注意：真正的代码全文、代码块关键词检索建议写入 ES；自然语言语义检索建议写入向量数据库，SQL 不承担大规模全文检索
-- =========================
CREATE TABLE IF NOT EXISTS code_asset_structure (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  asset_id BIGINT NOT NULL COMMENT '资产ID',
  node_path VARCHAR(255) NOT NULL COMMENT '结构路径，如 HybridCodeSearchService/VectorStore/similarity',
  node_level INT NOT NULL DEFAULT 1 COMMENT '层级',
  node_type VARCHAR(32) NOT NULL DEFAULT 'METHOD' COMMENT '节点类型：CLASS/METHOD/FIELD/INTERFACE',
  display_order INT NOT NULL DEFAULT 0 COMMENT '展示顺序',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id),
  KEY idx_code_asset_structure_asset_id (asset_id),
  KEY idx_code_asset_structure_order (asset_id, display_order),
  CONSTRAINT fk_code_asset_structure_asset_id FOREIGN KEY (asset_id) REFERENCES code_asset(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='代码资产结构树表';

-- =========================
-- 5. 代码资产注意事项表
-- 用于：搜索详情 cautions、资产详情说明
-- =========================
CREATE TABLE IF NOT EXISTS code_asset_caution (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  asset_id BIGINT NOT NULL COMMENT '资产ID',
  caution_text VARCHAR(500) NOT NULL COMMENT '注意事项内容',
  display_order INT NOT NULL DEFAULT 0 COMMENT '展示顺序',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id),
  KEY idx_code_asset_caution_asset_id (asset_id),
  CONSTRAINT fk_code_asset_caution_asset_id FOREIGN KEY (asset_id) REFERENCES code_asset(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='代码资产注意事项表';

-- =========================
-- 6. 资产解析任务表
-- 用于：上传异步任务、工作台 recentTasks、轮询状态
-- 后续完整流水线：JavaParser 解析 -> AI 总结 -> ES 建索引 -> 向量数据库入库 -> 更新资产状态
-- =========================
CREATE TABLE IF NOT EXISTS asset_ingest_task (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  task_id VARCHAR(64) NOT NULL COMMENT '任务ID',
  task_type VARCHAR(32) NOT NULL DEFAULT 'ASSET_INGEST' COMMENT '任务类型：ASSET_INGEST/ASSET_REPARSE/VECTOR_REINDEX',
  asset_id BIGINT DEFAULT NULL COMMENT '关联资产ID',
  asset_name VARCHAR(128) NOT NULL COMMENT '资产名称快照',
  language VARCHAR(32) DEFAULT NULL COMMENT '代码语言',
  owner_name VARCHAR(64) DEFAULT NULL COMMENT '归属团队或负责人快照',
  status VARCHAR(32) NOT NULL DEFAULT 'PENDING' COMMENT '状态：PENDING/PROCESSING/SUCCESS/FAILED/CANCELLED',
  progress INT NOT NULL DEFAULT 0 COMMENT '进度 0-100',
  current_stage VARCHAR(32) NOT NULL DEFAULT 'SUBMITTED' COMMENT '当前阶段：SUBMITTED/AST_PARSING/LLM_SUMMARIZING/VECTORIZING/PERSISTING/COMPLETED/FAILED',
  current_stage_desc VARCHAR(64) NOT NULL DEFAULT '已提交' COMMENT '当前阶段说明',
  error_message VARCHAR(500) DEFAULT NULL COMMENT '错误信息',
  summary TEXT DEFAULT NULL COMMENT '解析生成摘要',
  created_by BIGINT NOT NULL COMMENT '创建人',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_asset_ingest_task_task_id (task_id),
  KEY idx_asset_ingest_task_created_by (created_by),
  KEY idx_asset_ingest_task_status (status),
  KEY idx_asset_ingest_task_updated_at (updated_at),
  CONSTRAINT fk_asset_ingest_task_created_by FOREIGN KEY (created_by) REFERENCES sys_user(id),
  CONSTRAINT fk_asset_ingest_task_asset_id FOREIGN KEY (asset_id) REFERENCES code_asset(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='资产解析任务表';

-- =========================
-- 7. 资产反馈统计表
-- 用于：工作台 recentAssets.reuseCount、团队复用次数、热门资产、看板数据
-- =========================
CREATE TABLE IF NOT EXISTS asset_feedback_stat (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  asset_id BIGINT NOT NULL COMMENT '资产ID',
  like_count BIGINT NOT NULL DEFAULT 0 COMMENT '点赞数',
  dislike_count BIGINT NOT NULL DEFAULT 0 COMMENT '点踩数',
  reuse_count BIGINT NOT NULL DEFAULT 0 COMMENT '复用次数',
  view_count BIGINT NOT NULL DEFAULT 0 COMMENT '浏览次数',
  report_count BIGINT NOT NULL DEFAULT 0 COMMENT '举报次数',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_asset_feedback_stat_asset_id (asset_id),
  KEY idx_asset_feedback_stat_reuse_count (reuse_count),
  KEY idx_asset_feedback_stat_like_count (like_count),
  KEY idx_asset_feedback_stat_report_count (report_count),
  CONSTRAINT fk_asset_feedback_stat_asset_id FOREIGN KEY (asset_id) REFERENCES code_asset(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='资产反馈统计表';

-- =========================
-- 8. 资产反馈明细表
-- 用于：POST /api/v1/assets/{assetId}/vote，记录用户点赞/点踩/举报行为，避免重复操作
-- =========================
CREATE TABLE IF NOT EXISTS asset_feedback_record (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  asset_id BIGINT NOT NULL COMMENT '资产ID',
  user_id BIGINT NOT NULL COMMENT '用户ID',
  feedback_type VARCHAR(32) NOT NULL COMMENT '反馈类型：LIKE/DISLIKE/REPORT',
  feedback_value TINYINT NOT NULL DEFAULT 1 COMMENT '值：1表示有效',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_asset_feedback_record_asset_user_type (asset_id, user_id, feedback_type),
  KEY idx_asset_feedback_record_user_id (user_id),
  KEY idx_asset_feedback_record_type (feedback_type),
  CONSTRAINT fk_asset_feedback_record_asset_id FOREIGN KEY (asset_id) REFERENCES code_asset(id),
  CONSTRAINT fk_asset_feedback_record_user_id FOREIGN KEY (user_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='资产反馈明细表';

-- =========================
-- 9. 搜索查询统计表
-- 用于：热门搜索词、搜索看板趋势
-- =========================
CREATE TABLE IF NOT EXISTS search_query_stat (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  query_text VARCHAR(255) NOT NULL COMMENT '搜索词',
  query_count BIGINT NOT NULL DEFAULT 1 COMMENT '累计搜索次数',
  department VARCHAR(64) NOT NULL DEFAULT '' COMMENT '部门维度',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_search_query_stat_query_text_department (query_text, department),
  KEY idx_search_query_stat_query_count (query_count)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='搜索查询统计表';

-- =========================
-- 10. 搜索历史表
-- 用于：记录用户搜索历史、后续个性化推荐
-- =========================
CREATE TABLE IF NOT EXISTS user_search_history (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  user_id BIGINT NOT NULL COMMENT '用户ID',
  query_text VARCHAR(255) NOT NULL COMMENT '搜索词',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id),
  KEY idx_user_search_history_user_id (user_id),
  KEY idx_user_search_history_created_at (created_at),
  CONSTRAINT fk_user_search_history_user_id FOREIGN KEY (user_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户搜索历史表';

-- =========================
-- 11. 搜索结果点击表
-- 用于：记录某次搜索后用户点击了哪个资产，支撑重排优化与热门统计
-- =========================
CREATE TABLE IF NOT EXISTS search_result_click (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  user_id BIGINT NOT NULL COMMENT '用户ID',
  query_text VARCHAR(255) NOT NULL COMMENT '搜索词快照',
  asset_id BIGINT NOT NULL COMMENT '被点击资产ID',
  rank_no INT NOT NULL DEFAULT 1 COMMENT '点击时所在排名',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id),
  KEY idx_search_result_click_user_id (user_id),
  KEY idx_search_result_click_asset_id (asset_id),
  KEY idx_search_result_click_created_at (created_at),
  CONSTRAINT fk_search_result_click_user_id FOREIGN KEY (user_id) REFERENCES sys_user(id),
  CONSTRAINT fk_search_result_click_asset_id FOREIGN KEY (asset_id) REFERENCES code_asset(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='搜索结果点击表';

-- =========================
-- 12. 智能适配任务表
-- 用于：适配模块输入输出、历史记录、状态追踪
-- =========================
CREATE TABLE IF NOT EXISTS adapt_task (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  task_id VARCHAR(64) NOT NULL COMMENT '适配任务ID',
  asset_id BIGINT NOT NULL COMMENT '源资产ID',
  user_id BIGINT NOT NULL COMMENT '发起用户ID',
  project_context TEXT NOT NULL COMMENT '新项目上下文/改写规则',
  input_code MEDIUMTEXT COMMENT '输入代码快照',
  output_code MEDIUMTEXT COMMENT '生成代码结果',
  status VARCHAR(32) NOT NULL DEFAULT 'PENDING' COMMENT '状态：PENDING/STREAMING/SUCCESS/FAILED/CANCELLED',
  error_message VARCHAR(500) DEFAULT NULL COMMENT '错误信息',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_adapt_task_task_id (task_id),
  KEY idx_adapt_task_asset_id (asset_id),
  KEY idx_adapt_task_user_id (user_id),
  KEY idx_adapt_task_status (status),
  CONSTRAINT fk_adapt_task_asset_id FOREIGN KEY (asset_id) REFERENCES code_asset(id),
  CONSTRAINT fk_adapt_task_user_id FOREIGN KEY (user_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='智能适配任务表';

-- =========================
-- 13. 工作台快捷入口配置表（可选但建议保留）
-- 用于：quickActions 配置化，避免后端写死
-- =========================
CREATE TABLE IF NOT EXISTS workbench_action_config (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  action_key VARCHAR(32) NOT NULL COMMENT '入口key：upload/search/adapt/dashboard',
  title VARCHAR(64) NOT NULL COMMENT '标题',
  path VARCHAR(128) NOT NULL COMMENT '前端路径',
  is_enabled TINYINT NOT NULL DEFAULT 1 COMMENT '是否启用：1启用 0停用',
  sort_no INT NOT NULL DEFAULT 0 COMMENT '排序',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_workbench_action_config_action_key (action_key),
  KEY idx_workbench_action_config_sort_no (sort_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='工作台快捷入口配置表';

-- =========================
-- 15. 每日部门看板统计表
-- 用于：dashboard 趋势图、部门维度复用趋势、节省工时等报表
-- =========================
CREATE TABLE IF NOT EXISTS dashboard_daily_stat (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  stat_date DATE NOT NULL COMMENT '统计日期',
  department VARCHAR(64) NOT NULL DEFAULT '' COMMENT '部门维度',
  asset_count BIGINT NOT NULL DEFAULT 0 COMMENT '累计资产数',
  upload_count BIGINT NOT NULL DEFAULT 0 COMMENT '当日上传数',
  reuse_count BIGINT NOT NULL DEFAULT 0 COMMENT '当日复用数',
  like_count BIGINT NOT NULL DEFAULT 0 COMMENT '当日点赞数',
  active_team_count BIGINT NOT NULL DEFAULT 0 COMMENT '活跃团队数',
  saved_hours DECIMAL(12,2) NOT NULL DEFAULT 0 COMMENT '节省工时',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_dashboard_daily_stat_stat_date_department (stat_date, department),
  KEY idx_dashboard_daily_stat_stat_date (stat_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='每日看板统计表';

SET FOREIGN_KEY_CHECKS = 1;
