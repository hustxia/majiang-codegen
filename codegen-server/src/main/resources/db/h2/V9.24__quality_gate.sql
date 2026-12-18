-- H2 MODE=MySQL 版本（demo 模式用），由 convert_sql_to_h2.py 自动生成
-- 原始脚本: docs/sql/V9.24__quality_gate.sql
-- 转换记录:

CREATE TABLE IF NOT EXISTS `gen_quality_report` (
  id bigint NOT NULL,
  project_id bigint DEFAULT NULL,
  table_ids varchar(1000) DEFAULT '',
  engine varchar(20) NOT NULL DEFAULT 'DET',
  llm_state varchar(20) NOT NULL DEFAULT 'DISABLED',
  status varchar(20) NOT NULL DEFAULT 'PASS',
  blocked tinyint NOT NULL DEFAULT 0,
  blocker_count int NOT NULL DEFAULT 0,
  warn_count int NOT NULL DEFAULT 0,
  issue_count int NOT NULL DEFAULT 0,
  file_count int NOT NULL DEFAULT 0,
  rule_count int NOT NULL DEFAULT 0,
  degraded tinyint NOT NULL DEFAULT 0,
  degraded_reason varchar(500) DEFAULT '',
  message varchar(500) DEFAULT '',
  elapsed_ms bigint NOT NULL DEFAULT 0,
  create_time datetime DEFAULT CURRENT_TIMESTAMP,
  update_time datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  create_by bigint DEFAULT NULL,
  update_by bigint DEFAULT NULL,
  deleted tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (id)
);

CREATE INDEX IF NOT EXISTS `idx_quality_proj` ON `gen_quality_report` (project_id, create_time);

COMMENT ON TABLE `gen_quality_report` IS '生成代码质量门禁报告';

COMMENT ON COLUMN `gen_quality_report`.`id` IS '雪花ID';

COMMENT ON COLUMN `gen_quality_report`.`project_id` IS '项目ID(sys_project.id)';

COMMENT ON COLUMN `gen_quality_report`.`table_ids` IS '本次扫描的表ID列表(逗号分隔)';

COMMENT ON COLUMN `gen_quality_report`.`engine` IS '引擎组合:DET/DET+LLM';

COMMENT ON COLUMN `gen_quality_report`.`llm_state` IS 'LLM状态:APPLIED/DEGRADED/DISABLED';

COMMENT ON COLUMN `gen_quality_report`.`status` IS '结论:PASS/FAIL';

COMMENT ON COLUMN `gen_quality_report`.`blocked` IS '是否命中BLOCKER';

COMMENT ON COLUMN `gen_quality_report`.`blocker_count` IS 'BLOCKER数';

COMMENT ON COLUMN `gen_quality_report`.`warn_count` IS 'WARN数';

COMMENT ON COLUMN `gen_quality_report`.`issue_count` IS '问题总数';

COMMENT ON COLUMN `gen_quality_report`.`file_count` IS '扫描文件数';

COMMENT ON COLUMN `gen_quality_report`.`rule_count` IS '启用规则数';

COMMENT ON COLUMN `gen_quality_report`.`degraded` IS 'LLM是否降级';

COMMENT ON COLUMN `gen_quality_report`.`degraded_reason` IS '降级原因';

COMMENT ON COLUMN `gen_quality_report`.`message` IS '摘要';

COMMENT ON COLUMN `gen_quality_report`.`elapsed_ms` IS '耗时ms';

CREATE TABLE IF NOT EXISTS `gen_quality_issue` (
  id bigint NOT NULL,
  report_id bigint NOT NULL,
  rule_id varchar(20) NOT NULL,
  category varchar(20) DEFAULT '',
  engine varchar(10) NOT NULL DEFAULT 'DET',
  severity varchar(20) NOT NULL,
  file_path varchar(500) DEFAULT '',
  line_no bigint NOT NULL DEFAULT 0,
  message varchar(1000) DEFAULT '',
  bad_snippet text,
  fix_snippet text,
  source_ref varchar(300) DEFAULT '',
  create_time datetime DEFAULT CURRENT_TIMESTAMP,
  update_time datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  create_by bigint DEFAULT NULL,
  update_by bigint DEFAULT NULL,
  deleted tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (id)
);

CREATE INDEX IF NOT EXISTS `idx_quality_issue` ON `gen_quality_issue` (report_id, severity);

COMMENT ON TABLE `gen_quality_issue` IS '质量门禁行级问题明细';

COMMENT ON COLUMN `gen_quality_issue`.`id` IS '雪花ID';

COMMENT ON COLUMN `gen_quality_issue`.`report_id` IS '报告ID(gen_quality_report.id)';

COMMENT ON COLUMN `gen_quality_issue`.`rule_id` IS '规则ID(Q001..Q052)';

COMMENT ON COLUMN `gen_quality_issue`.`category` IS '分类:JAVA/VUE/JS/SQL/CONFIG';

COMMENT ON COLUMN `gen_quality_issue`.`engine` IS '引擎:DET/LLM';

COMMENT ON COLUMN `gen_quality_issue`.`severity` IS '级别:BLOCKER/WARN';

COMMENT ON COLUMN `gen_quality_issue`.`file_path` IS '文件相对路径';

COMMENT ON COLUMN `gen_quality_issue`.`line_no` IS '行号(0=与行无关)';

COMMENT ON COLUMN `gen_quality_issue`.`message` IS '问题描述';

COMMENT ON COLUMN `gen_quality_issue`.`bad_snippet` IS '❌ 命中片段';

COMMENT ON COLUMN `gen_quality_issue`.`fix_snippet` IS '✅ 修正示例';

COMMENT ON COLUMN `gen_quality_issue`.`source_ref` IS '坑库来源';
