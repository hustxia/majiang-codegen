-- H2 MODE=MySQL 版本（demo 模式用），由 convert_sql_to_h2.py 自动生成
-- 原始脚本: docs/sql/V9.28__polish_enums_refs.sql
-- 转换记录:

CREATE TABLE IF NOT EXISTS `gen_polish_candidate` (
  id bigint NOT NULL,
  project_id bigint NOT NULL,
  column_id bigint NOT NULL,
  table_name varchar(128) NOT NULL DEFAULT '',
  column_name varchar(128) NOT NULL DEFAULT '',
  target_kind varchar(16) NOT NULL,
  candidate varchar(128) NOT NULL DEFAULT '',
  confidence decimal(5,4) NOT NULL DEFAULT 0,
  source varchar(16) NOT NULL DEFAULT 'AUTO',
  status varchar(16) NOT NULL DEFAULT 'PENDING',
  reason varchar(500) NOT NULL DEFAULT '',
  create_by bigint DEFAULT NULL,
  create_time datetime DEFAULT CURRENT_TIMESTAMP,
  update_by bigint DEFAULT NULL,
  update_time datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  CONSTRAINT `uk_polish_cand` UNIQUE (column_id, target_kind, candidate, deleted)
);

COMMENT ON COLUMN `gen_polish_candidate`.`id` IS '雪花ID';

COMMENT ON COLUMN `gen_polish_candidate`.`project_id` IS '所属项目';

COMMENT ON COLUMN `gen_polish_candidate`.`column_id` IS 'gen_table_column.id';

COMMENT ON COLUMN `gen_polish_candidate`.`table_name` IS '表名(快照,便于对账)';

COMMENT ON COLUMN `gen_polish_candidate`.`column_name` IS '列名(快照)';

COMMENT ON COLUMN `gen_polish_candidate`.`target_kind` IS 'ENUM/REF';

COMMENT ON COLUMN `gen_polish_candidate`.`candidate` IS 'ENUM:dictType编码 / REF:目标表名';

COMMENT ON COLUMN `gen_polish_candidate`.`confidence` IS '置信度 0~1';

COMMENT ON COLUMN `gen_polish_candidate`.`source` IS 'AUTO/MANUAL';

COMMENT ON COLUMN `gen_polish_candidate`.`status` IS 'PENDING/APPLIED/SKIPPED/REJECTED';

COMMENT ON COLUMN `gen_polish_candidate`.`reason` IS '推断依据/未识别原因';

CREATE TABLE IF NOT EXISTS `gen_polish_sync_log` (
  id bigint NOT NULL,
  project_id bigint NOT NULL,
  candidate_id bigint NOT NULL,
  column_id bigint NOT NULL,
  target_kind varchar(16) NOT NULL,
  target varchar(128) NOT NULL DEFAULT '',
  dry_run tinyint NOT NULL DEFAULT 1,
  backend_ok tinyint NOT NULL DEFAULT 0,
  frontend_ok tinyint NOT NULL DEFAULT 0,
  dict_ok tinyint NOT NULL DEFAULT 0,
  result varchar(16) NOT NULL DEFAULT 'SKIPPED',
  error_msg varchar(1000) NOT NULL DEFAULT '',
  create_by bigint DEFAULT NULL,
  create_time datetime DEFAULT CURRENT_TIMESTAMP,
  update_by bigint DEFAULT NULL,
  update_time datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (id)
);

CREATE INDEX IF NOT EXISTS `idx_polish_log_proj` ON `gen_polish_sync_log` (project_id, create_time);

CREATE INDEX IF NOT EXISTS `idx_polish_log_cand` ON `gen_polish_sync_log` (candidate_id);

COMMENT ON TABLE `gen_polish_sync_log` IS '后处理三处同步留痕';

COMMENT ON COLUMN `gen_polish_sync_log`.`id` IS '雪花ID';

COMMENT ON COLUMN `gen_polish_sync_log`.`target_kind` IS 'ENUM/REF';

COMMENT ON COLUMN `gen_polish_sync_log`.`target` IS 'dictType或refTable';

COMMENT ON COLUMN `gen_polish_sync_log`.`dry_run` IS '1预览 0实际写盘';

COMMENT ON COLUMN `gen_polish_sync_log`.`backend_ok` IS '后端枚举类写入';

COMMENT ON COLUMN `gen_polish_sync_log`.`frontend_ok` IS '前端字典写入';

COMMENT ON COLUMN `gen_polish_sync_log`.`dict_ok` IS '数据字典表写入';

COMMENT ON COLUMN `gen_polish_sync_log`.`result` IS 'SUCCESS/SKIPPED/FAILED';

CREATE TABLE IF NOT EXISTS `gen_polish_metric` (
  id bigint NOT NULL,
  project_id bigint NOT NULL,
  enum_total int NOT NULL DEFAULT 0,
  enum_hit int NOT NULL DEFAULT 0,
  ref_total int NOT NULL DEFAULT 0,
  ref_hit int NOT NULL DEFAULT 0,
  enum_rate decimal(5,4) NOT NULL DEFAULT 0,
  ref_rate decimal(5,4) NOT NULL DEFAULT 0,
  snapshot_time datetime NOT NULL,
  create_by bigint DEFAULT NULL,
  create_time datetime DEFAULT CURRENT_TIMESTAMP,
  update_by bigint DEFAULT NULL,
  update_time datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (id)
);

CREATE INDEX IF NOT EXISTS `idx_polish_metric_proj` ON `gen_polish_metric` (project_id, snapshot_time);

COMMENT ON TABLE `gen_polish_metric` IS '后处理命中度快照';

COMMENT ON COLUMN `gen_polish_metric`.`id` IS '雪花ID';

COMMENT ON COLUMN `gen_polish_metric`.`enum_total` IS '应识别枚举字段数(分母)';

COMMENT ON COLUMN `gen_polish_metric`.`enum_hit` IS '已识别枚举字段数(分子)';

COMMENT ON COLUMN `gen_polish_metric`.`ref_total` IS '应识别关联字段数(分母)';

COMMENT ON COLUMN `gen_polish_metric`.`ref_hit` IS '已识别关联字段数(分子)';

COMMENT ON COLUMN `gen_polish_metric`.`enum_rate` IS '枚举命中率';

COMMENT ON COLUMN `gen_polish_metric`.`ref_rate` IS '关联命中率';

COMMENT ON COLUMN `gen_polish_metric`.`snapshot_time` IS '快照时间';
