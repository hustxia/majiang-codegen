-- V4.30 M2.3 枚举与关联后处理引擎：候选 / 留痕 / 命中度快照
-- 幂等设计：全部 CREATE TABLE IF NOT EXISTS，可重复执行
-- 基线：gen_table_column.dict_type / ref_table 已存在（V1.0），本脚本只新增辅助表，不改既有列

CREATE TABLE IF NOT EXISTS gen_polish_candidate (
  id            bigint       NOT NULL COMMENT '雪花ID',
  project_id    bigint       NOT NULL COMMENT '所属项目',
  column_id     bigint       NOT NULL COMMENT 'gen_table_column.id',
  table_name    varchar(128) NOT NULL DEFAULT '' COMMENT '表名(快照,便于对账)',
  column_name   varchar(128) NOT NULL DEFAULT '' COMMENT '列名(快照)',
  target_kind   varchar(16)  NOT NULL COMMENT 'ENUM/REF',
  candidate     varchar(128) NOT NULL DEFAULT '' COMMENT 'ENUM:dictType编码 / REF:目标表名',
  confidence    decimal(5,4) NOT NULL DEFAULT 0 COMMENT '置信度 0~1',
  source        varchar(16)  NOT NULL DEFAULT 'AUTO' COMMENT 'AUTO/MANUAL',
  status        varchar(16)  NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/APPLIED/SKIPPED/REJECTED',
  reason        varchar(500) NOT NULL DEFAULT '' COMMENT '推断依据/未识别原因',
  create_by     bigint       DEFAULT NULL,
  create_time   datetime     DEFAULT CURRENT_TIMESTAMP,
  update_by     bigint       DEFAULT NULL,
  update_time   datetime     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted       tinyint      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_polish_cand (column_id, target_kind, candidate, deleted),
  KEY idx_polish_proj (project_id, target_kind, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='后处理候选(枚举/关联)';

CREATE TABLE IF NOT EXISTS gen_polish_sync_log (
  id            bigint       NOT NULL COMMENT '雪花ID',
  project_id    bigint       NOT NULL,
  candidate_id  bigint       NOT NULL,
  column_id     bigint       NOT NULL,
  target_kind   varchar(16)  NOT NULL COMMENT 'ENUM/REF',
  target        varchar(128) NOT NULL DEFAULT '' COMMENT 'dictType或refTable',
  dry_run       tinyint      NOT NULL DEFAULT 1 COMMENT '1预览 0实际写盘',
  backend_ok    tinyint      NOT NULL DEFAULT 0 COMMENT '后端枚举类写入',
  frontend_ok   tinyint      NOT NULL DEFAULT 0 COMMENT '前端字典写入',
  dict_ok       tinyint      NOT NULL DEFAULT 0 COMMENT '数据字典表写入',
  result        varchar(16)  NOT NULL DEFAULT 'SKIPPED' COMMENT 'SUCCESS/SKIPPED/FAILED',
  error_msg     varchar(1000) NOT NULL DEFAULT '',
  create_by     bigint       DEFAULT NULL,
  create_time   datetime     DEFAULT CURRENT_TIMESTAMP,
  update_by     bigint       DEFAULT NULL,
  update_time   datetime     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted       tinyint      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_polish_log_proj (project_id, create_time),
  KEY idx_polish_log_cand (candidate_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='后处理三处同步留痕';

CREATE TABLE IF NOT EXISTS gen_polish_metric (
  id            bigint       NOT NULL COMMENT '雪花ID',
  project_id    bigint       NOT NULL,
  enum_total    int          NOT NULL DEFAULT 0 COMMENT '应识别枚举字段数(分母)',
  enum_hit      int          NOT NULL DEFAULT 0 COMMENT '已识别枚举字段数(分子)',
  ref_total     int          NOT NULL DEFAULT 0 COMMENT '应识别关联字段数(分母)',
  ref_hit       int          NOT NULL DEFAULT 0 COMMENT '已识别关联字段数(分子)',
  enum_rate     decimal(5,4) NOT NULL DEFAULT 0 COMMENT '枚举命中率',
  ref_rate      decimal(5,4) NOT NULL DEFAULT 0 COMMENT '关联命中率',
  snapshot_time datetime     NOT NULL COMMENT '快照时间',
  create_by     bigint       DEFAULT NULL,
  create_time   datetime     DEFAULT CURRENT_TIMESTAMP,
  update_by     bigint       DEFAULT NULL,
  update_time   datetime     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted       tinyint      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_polish_metric_proj (project_id, snapshot_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='后处理命中度快照';
