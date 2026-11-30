-- V4.30 M2.3 补齐：后处理自定义规则
-- 幂等设计：CREATE TABLE IF NOT EXISTS，可重复执行
-- 复用既有 gen_polish_candidate / sync_log / metric，不新建并行识别体系

CREATE TABLE IF NOT EXISTS gen_polish_rule (
  id             bigint       NOT NULL COMMENT '雪花ID',
  project_id     bigint       NOT NULL COMMENT '所属项目',
  rule_name      varchar(64)  NOT NULL DEFAULT '' COMMENT '规则名称',
  rule_type      varchar(16)  NOT NULL COMMENT 'DICT/REF',
  match_field    varchar(32)  NOT NULL COMMENT 'COLUMN_NAME/COLUMN_COMMENT/COLUMN_TYPE',
  match_pattern  varchar(200) NOT NULL DEFAULT '' COMMENT 'Java 正则',
  target_config  text         NOT NULL COMMENT 'DICT:{dictCode,...} / REF:{refTable,refLabel}',
  priority       int          NOT NULL DEFAULT 0 COMMENT '越大越优先',
  enabled        tinyint      NOT NULL DEFAULT 1 COMMENT '1启用 0停用',
  create_by      bigint       DEFAULT NULL,
  create_time    datetime     DEFAULT CURRENT_TIMESTAMP,
  update_by      bigint       DEFAULT NULL,
  update_time    datetime     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted        tinyint      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_polish_rule_proj (project_id, enabled, priority)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='后处理自定义规则';
