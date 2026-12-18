-- V10.8 云边分层推理路由：路由策略 / 决策日志
-- 幂等：CREATE TABLE IF NOT EXISTS；雪花 ID；审计列齐全；deleted 逻辑删除；utf8mb4

CREATE TABLE IF NOT EXISTS gen_infer_route_policy (
  id             bigint      NOT NULL COMMENT '雪花ID',
  task_type      varchar(32) NOT NULL COMMENT '任务类型: MODELING/GENERATE/VERIFY/CHAT/SENSITIVE',
  sensitivity    varchar(16) NOT NULL DEFAULT 'NORMAL' COMMENT '敏感度: SENSITIVE/NORMAL',
  preferred_tier varchar(16) NOT NULL DEFAULT 'LOCAL' COMMENT '首选层: LOCAL/CLOUD/AUTO',
  reason         varchar(300) NOT NULL DEFAULT '' COMMENT '策略理由',
  enabled        tinyint     NOT NULL DEFAULT 1 COMMENT '是否启用',
  create_by      bigint      DEFAULT NULL,
  create_time    datetime    DEFAULT CURRENT_TIMESTAMP,
  update_by      bigint      DEFAULT NULL,
  update_time    datetime    DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted        tinyint     NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_inferpolicy (task_type, deleted),
  KEY idx_inferpolicy_en (enabled)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='云边推理路由策略（V10.8）';

CREATE TABLE IF NOT EXISTS gen_infer_route_log (
  id            bigint      NOT NULL COMMENT '雪花ID',
  task_type     varchar(32) NOT NULL COMMENT '任务类型',
  sensitivity   varchar(16) NOT NULL DEFAULT 'NORMAL' COMMENT '敏感度',
  decision      varchar(16) NOT NULL COMMENT '决策: LOCAL/CLOUD/OFFLINE_BLOCKED/FALLBACK_CLOUD',
  model         varchar(64) NOT NULL DEFAULT '' COMMENT '目标模型标识',
  reason        varchar(300) NOT NULL DEFAULT '' COMMENT '决策理由（可观测）',
  offline       tinyint     NOT NULL DEFAULT 0 COMMENT '本次是否离线',
  local_capable tinyint     NOT NULL DEFAULT 1 COMMENT '本地是否具备该任务能力',
  success       tinyint     NOT NULL DEFAULT 1 COMMENT '执行是否成功',
  cost_ms       int         NOT NULL DEFAULT 0,
  create_by     bigint      DEFAULT NULL,
  create_time   datetime    DEFAULT CURRENT_TIMESTAMP,
  update_by     bigint      DEFAULT NULL,
  update_time   datetime    DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted       tinyint     NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_inferlog_time (create_time),
  KEY idx_inferlog_decision (decision)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='云边推理路由决策日志（V10.8）';
