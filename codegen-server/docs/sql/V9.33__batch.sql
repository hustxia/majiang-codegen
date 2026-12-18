-- V9.33 数据批量操作能力包：批次主表 / 明细 / 幂等记录 + 乐观锁列
-- 对应规划：docs/代码生成器-V9.30-规划.md（内部实现号顺延）

CREATE TABLE IF NOT EXISTS gen_batch_job (
  id              BIGINT       NOT NULL COMMENT '主键',
  batch_no        VARCHAR(64)  NOT NULL COMMENT '批号：时间戳+序号+UUID',
  biz_type        VARCHAR(64)  NOT NULL COMMENT '业务类型，如 gen_table',
  operation       VARCHAR(16)  NOT NULL COMMENT 'CREATE/UPDATE/DELETE/IMPORT',
  mode            VARCHAR(24)  NOT NULL DEFAULT 'SHARD' COMMENT 'SHARD/ALL_OR_NOTHING',
  status          VARCHAR(16)  NOT NULL DEFAULT 'INIT' COMMENT 'INIT/RUNNING/SUCCESS/PARTIAL/FAILED',
  total_rows      INT          NOT NULL DEFAULT 0,
  ok_rows         INT          NOT NULL DEFAULT 0,
  fail_rows       INT          NOT NULL DEFAULT 0,
  total_shards    INT          NOT NULL DEFAULT 0,
  done_shards     INT          NOT NULL DEFAULT 0,
  idempotency_key VARCHAR(128) NULL,
  fingerprint     VARCHAR(64)  NULL,
  request_by      VARCHAR(64)  NULL,
  start_time      DATETIME     NULL,
  end_time        DATETIME     NULL,
  fail_summary    VARCHAR(500) NULL,
  deleted         TINYINT      NOT NULL DEFAULT 0,
  create_by       BIGINT       NULL,
  create_time     DATETIME     NULL,
  update_by       BIGINT       NULL,
  update_time     DATETIME     NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_batch_no (batch_no),
  UNIQUE KEY uk_idem (idempotency_key, fingerprint)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='批量操作批次主表';

CREATE TABLE IF NOT EXISTS gen_batch_item (
  id          BIGINT       NOT NULL,
  batch_no    VARCHAR(64)  NOT NULL,
  row_no      INT          NOT NULL COMMENT '原始行号（从1开始）',
  biz_id      VARCHAR(64)  NULL COMMENT '业务主键（字符串化）',
  operation   VARCHAR(16)  NOT NULL,
  status      VARCHAR(16)  NOT NULL COMMENT 'SUCCESS/FAILED/SKIPPED',
  fail_reason VARCHAR(500) NULL,
  raw_json    TEXT         NULL COMMENT '原始值摘要',
  result_id   VARCHAR(64)  NULL COMMENT '落库后主键（字符串）',
  deleted     TINYINT      NOT NULL DEFAULT 0,
  create_by   BIGINT       NULL,
  create_time DATETIME     NULL,
  update_by   BIGINT       NULL,
  update_time DATETIME     NULL,
  PRIMARY KEY (id),
  KEY idx_batch_no (batch_no, row_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='批量操作逐条明细';

CREATE TABLE IF NOT EXISTS gen_batch_idempotency (
  id              BIGINT       NOT NULL,
  idempotency_key VARCHAR(128) NOT NULL,
  fingerprint     VARCHAR(64)  NOT NULL,
  batch_no        VARCHAR(64)  NOT NULL,
  status          VARCHAR(16)  NOT NULL DEFAULT 'PROCESSING',
  response_json   TEXT         NULL,
  deleted         TINYINT      NOT NULL DEFAULT 0,
  create_by       BIGINT       NULL,
  create_time     DATETIME     NULL,
  update_by       BIGINT       NULL,
  update_time     DATETIME     NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_key_fp (idempotency_key, fingerprint)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='批量操作幂等记录';

-- 只新增列，不改既有列语义（坑库 N+13：审计列不得漏；铁律 6：ADD COLUMN 允许）
-- MySQL 不支持 ADD COLUMN IF NOT EXISTS，按信息_schema 判定保证二遍执行幂等
SET @c := (SELECT COUNT(*) FROM information_schema.COLUMNS
           WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'gen_table' AND COLUMN_NAME = 'version');
SET @s := IF(@c = 0,
  'ALTER TABLE gen_table ADD COLUMN version INT NOT NULL DEFAULT 0 COMMENT ''乐观锁版本''',
  'SELECT 1');
PREPARE stmt FROM @s; EXECUTE stmt; DEALLOCATE PREPARE stmt;
