-- H2 MODE=MySQL 版本（demo 模式用），由 convert_sql_to_h2.py 自动生成
-- 原始脚本: docs/sql/V9.31__polish_rule.sql
-- 转换记录:

CREATE TABLE IF NOT EXISTS `gen_polish_rule` (
  id bigint NOT NULL,
  project_id bigint NOT NULL,
  rule_name varchar(64) NOT NULL DEFAULT '',
  rule_type varchar(16) NOT NULL,
  match_field varchar(32) NOT NULL,
  match_pattern varchar(200) NOT NULL DEFAULT '',
  target_config text NOT NULL,
  priority int NOT NULL DEFAULT 0,
  enabled tinyint NOT NULL DEFAULT 1,
  create_by bigint DEFAULT NULL,
  create_time datetime DEFAULT CURRENT_TIMESTAMP,
  update_by bigint DEFAULT NULL,
  update_time datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (id)
);

CREATE INDEX IF NOT EXISTS `idx_polish_rule_proj` ON `gen_polish_rule` (project_id, enabled, priority);

COMMENT ON TABLE `gen_polish_rule` IS '后处理自定义规则';

COMMENT ON COLUMN `gen_polish_rule`.`id` IS '雪花ID';

COMMENT ON COLUMN `gen_polish_rule`.`project_id` IS '所属项目';

COMMENT ON COLUMN `gen_polish_rule`.`rule_name` IS '规则名称';

COMMENT ON COLUMN `gen_polish_rule`.`rule_type` IS 'DICT/REF';

COMMENT ON COLUMN `gen_polish_rule`.`match_field` IS 'COLUMN_NAME/COLUMN_COMMENT/COLUMN_TYPE';

COMMENT ON COLUMN `gen_polish_rule`.`match_pattern` IS 'Java 正则';

COMMENT ON COLUMN `gen_polish_rule`.`target_config` IS 'DICT:{dictCode,...} / REF:{refTable,refLabel}';

COMMENT ON COLUMN `gen_polish_rule`.`priority` IS '越大越优先';

COMMENT ON COLUMN `gen_polish_rule`.`enabled` IS '1启用 0停用';
