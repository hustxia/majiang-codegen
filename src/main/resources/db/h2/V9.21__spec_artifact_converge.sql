-- H2 MODE=MySQL 版本（demo 模式用），由 convert_sql_to_h2.py 自动生成
-- 原始脚本: docs/sql/V9.21__spec_artifact_converge.sql
-- 转换记录:

CREATE TABLE IF NOT EXISTS `gen_spec_artifact` (
  id bigint NOT NULL,
  project_id bigint NOT NULL,
  artifact_type varchar(20) NOT NULL,
  version int NOT NULL DEFAULT 1,
  title varchar(128) NOT NULL DEFAULT '',
  yaml_meta text,
  content_md mediumtext,
  structured_json mediumtext,
  status varchar(20) NOT NULL DEFAULT 'DRAFT',
  create_time datetime DEFAULT CURRENT_TIMESTAMP,
  update_time datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  create_by bigint DEFAULT NULL,
  update_by bigint DEFAULT NULL,
  deleted tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (id)
);

COMMENT ON COLUMN `gen_spec_artifact`.`id` IS '雪花ID';

COMMENT ON COLUMN `gen_spec_artifact`.`project_id` IS '项目ID(sys_project.id)';

COMMENT ON COLUMN `gen_spec_artifact`.`artifact_type` IS '工件类型:CONSTITUTION/SPEC/PLAN/TABLES/TASKS';

COMMENT ON COLUMN `gen_spec_artifact`.`version` IS '版本号(同项目同类型递增)';

COMMENT ON COLUMN `gen_spec_artifact`.`title` IS '标题';

COMMENT ON COLUMN `gen_spec_artifact`.`yaml_meta` IS '结构化元数据JSON(对应Markdown front matter)';

COMMENT ON COLUMN `gen_spec_artifact`.`content_md` IS 'Markdown正文(人与Agent共读)';

COMMENT ON COLUMN `gen_spec_artifact`.`structured_json` IS '期望清单JSON(converge比对数据源)';

COMMENT ON COLUMN `gen_spec_artifact`.`status` IS '状态:DRAFT/CONFIRMED';

CREATE TABLE IF NOT EXISTS `gen_converge_report` (
  id bigint NOT NULL,
  project_id bigint NOT NULL,
  artifact_id bigint NOT NULL,
  spec_version int NOT NULL DEFAULT 1,
  ok_count int NOT NULL DEFAULT 0,
  missing_count int NOT NULL DEFAULT 0,
  extra_count int NOT NULL DEFAULT 0,
  status varchar(20) NOT NULL DEFAULT 'UNCONVERGED',
  create_time datetime DEFAULT CURRENT_TIMESTAMP,
  update_time datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  create_by bigint DEFAULT NULL,
  update_by bigint DEFAULT NULL,
  deleted tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (id)
);

CREATE INDEX IF NOT EXISTS `idx_conv_proj` ON `gen_converge_report` (project_id, create_time);

COMMENT ON TABLE `gen_converge_report` IS 'Converge规格对账报告';

COMMENT ON COLUMN `gen_converge_report`.`id` IS '雪花ID';

COMMENT ON COLUMN `gen_converge_report`.`project_id` IS '项目ID';

COMMENT ON COLUMN `gen_converge_report`.`artifact_id` IS '对账依据的spec工件ID(gen_spec_artifact.id)';

COMMENT ON COLUMN `gen_converge_report`.`spec_version` IS 'spec工件版本号';

COMMENT ON COLUMN `gen_converge_report`.`ok_count` IS '已实现项数';

COMMENT ON COLUMN `gen_converge_report`.`missing_count` IS '缺失项数';

COMMENT ON COLUMN `gen_converge_report`.`extra_count` IS '多余项数';

COMMENT ON COLUMN `gen_converge_report`.`status` IS '状态:CONVERGED/UNCONVERGED';

CREATE TABLE IF NOT EXISTS `gen_converge_item` (
  id bigint NOT NULL,
  report_id bigint NOT NULL,
  item_type varchar(10) NOT NULL,
  item_key varchar(200) NOT NULL,
  kind varchar(10) NOT NULL,
  source_ref varchar(200) DEFAULT '',
  suggestion varchar(500) DEFAULT '',
  create_time datetime DEFAULT CURRENT_TIMESTAMP,
  update_time datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  create_by bigint DEFAULT NULL,
  update_by bigint DEFAULT NULL,
  deleted tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (id)
);

CREATE INDEX IF NOT EXISTS `idx_conv_item` ON `gen_converge_item` (report_id, kind);

COMMENT ON TABLE `gen_converge_item` IS 'Converge对账明细';

COMMENT ON COLUMN `gen_converge_item`.`id` IS '雪花ID';

COMMENT ON COLUMN `gen_converge_item`.`report_id` IS '报告ID(gen_converge_report.id)';

COMMENT ON COLUMN `gen_converge_item`.`item_type` IS '项类型:TABLE/FIELD/ENUM';

COMMENT ON COLUMN `gen_converge_item`.`item_key` IS '项键:表名 / 表名.列名 / 字典编码';

COMMENT ON COLUMN `gen_converge_item`.`kind` IS '结论:OK/MISSING/EXTRA';

COMMENT ON COLUMN `gen_converge_item`.`source_ref` IS '规格来源(如 spec.md §二)';

COMMENT ON COLUMN `gen_converge_item`.`suggestion` IS '处理建议';
