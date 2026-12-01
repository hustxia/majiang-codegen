-- H2 MODE=MySQL 版本（demo 模式用），由 convert_sql_to_h2.py 自动生成
-- 原始脚本: docs/sql/V9.33__batch.sql
-- 转换记录:
-- [丢弃] information_schema 条件语句/诊断 SELECT
-- [条件DDL] ADD COLUMN IF NOT EXISTS gen_table version

CREATE TABLE IF NOT EXISTS `gen_batch_job` (
  id BIGINT NOT NULL,
  batch_no VARCHAR(64) NOT NULL,
  biz_type VARCHAR(64) NOT NULL,
  operation VARCHAR(16) NOT NULL,
  mode VARCHAR(24) NOT NULL DEFAULT 'SHARD',
  status VARCHAR(16) NOT NULL DEFAULT 'INIT',
  total_rows INT NOT NULL DEFAULT 0,
  ok_rows INT NOT NULL DEFAULT 0,
  fail_rows INT NOT NULL DEFAULT 0,
  total_shards INT NOT NULL DEFAULT 0,
  done_shards INT NOT NULL DEFAULT 0,
  idempotency_key VARCHAR(128) NULL,
  fingerprint VARCHAR(64) NULL,
  request_by VARCHAR(64) NULL,
  start_time DATETIME NULL,
  end_time DATETIME NULL,
  fail_summary VARCHAR(500) NULL,
  deleted TINYINT NOT NULL DEFAULT 0,
  create_by BIGINT NULL,
  create_time DATETIME NULL,
  update_by BIGINT NULL,
  update_time DATETIME NULL,
  PRIMARY KEY (id),
  CONSTRAINT `uk_batch_no` UNIQUE (batch_no),
  CONSTRAINT `uk_idem` UNIQUE (idempotency_key, fingerprint)
);

COMMENT ON TABLE `gen_batch_job` IS '批量操作批次主表';

COMMENT ON COLUMN `gen_batch_job`.`id` IS '主键';

COMMENT ON COLUMN `gen_batch_job`.`batch_no` IS '批号：时间戳+序号+UUID';

COMMENT ON COLUMN `gen_batch_job`.`biz_type` IS '业务类型，如 gen_table';

COMMENT ON COLUMN `gen_batch_job`.`operation` IS 'CREATE/UPDATE/DELETE/IMPORT';

COMMENT ON COLUMN `gen_batch_job`.`mode` IS 'SHARD/ALL_OR_NOTHING';

COMMENT ON COLUMN `gen_batch_job`.`status` IS 'INIT/RUNNING/SUCCESS/PARTIAL/FAILED';

CREATE TABLE IF NOT EXISTS `gen_batch_item` (
  id BIGINT NOT NULL,
  batch_no VARCHAR(64) NOT NULL,
  row_no INT NOT NULL,
  biz_id VARCHAR(64) NULL,
  operation VARCHAR(16) NOT NULL,
  status VARCHAR(16) NOT NULL,
  fail_reason VARCHAR(500) NULL,
  raw_json TEXT NULL,
  result_id VARCHAR(64) NULL,
  deleted TINYINT NOT NULL DEFAULT 0,
  create_by BIGINT NULL,
  create_time DATETIME NULL,
  update_by BIGINT NULL,
  update_time DATETIME NULL,
  PRIMARY KEY (id)
);

CREATE INDEX IF NOT EXISTS `idx_batch_no` ON `gen_batch_item` (batch_no, row_no);

COMMENT ON TABLE `gen_batch_item` IS '批量操作逐条明细';

COMMENT ON COLUMN `gen_batch_item`.`row_no` IS '原始行号（从1开始）';

COMMENT ON COLUMN `gen_batch_item`.`biz_id` IS '业务主键（字符串化）';

COMMENT ON COLUMN `gen_batch_item`.`status` IS 'SUCCESS/FAILED/SKIPPED';

COMMENT ON COLUMN `gen_batch_item`.`raw_json` IS '原始值摘要';

COMMENT ON COLUMN `gen_batch_item`.`result_id` IS '落库后主键（字符串）';

CREATE TABLE IF NOT EXISTS `gen_batch_idempotency` (
  id BIGINT NOT NULL,
  idempotency_key VARCHAR(128) NOT NULL,
  fingerprint VARCHAR(64) NOT NULL,
  batch_no VARCHAR(64) NOT NULL,
  status VARCHAR(16) NOT NULL DEFAULT 'PROCESSING',
  response_json TEXT NULL,
  deleted TINYINT NOT NULL DEFAULT 0,
  create_by BIGINT NULL,
  create_time DATETIME NULL,
  update_by BIGINT NULL,
  update_time DATETIME NULL,
  PRIMARY KEY (id),
  CONSTRAINT `uk_key_fp` UNIQUE (idempotency_key, fingerprint)
);

COMMENT ON TABLE `gen_batch_idempotency` IS '批量操作幂等记录';

ALTER TABLE `gen_table` ADD COLUMN IF NOT EXISTS version INT NOT NULL DEFAULT 0;

COMMENT ON COLUMN `gen_table`.`version` IS '乐观锁版本';
