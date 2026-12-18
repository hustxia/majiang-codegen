-- V10.7 上下文工程：压缩评测记录 / 最新规范片段库
-- 幂等：CREATE TABLE IF NOT EXISTS；雪花 ID；审计列齐全；deleted 逻辑删除；utf8mb4

CREATE TABLE IF NOT EXISTS gen_context_compress_log (
  id                bigint       NOT NULL COMMENT '雪花ID',
  scene             varchar(24)  NOT NULL COMMENT '场景: FRONTEND/BACKEND/GENERAL',
  raw_chars         int          NOT NULL DEFAULT 0 COMMENT '原始字符数',
  compressed_chars  int          NOT NULL DEFAULT 0 COMMENT '压缩后字符数',
  raw_tokens        int          NOT NULL DEFAULT 0 COMMENT '原始估算token',
  compressed_tokens int          NOT NULL DEFAULT 0 COMMENT '压缩后估算token',
  reduction_pct     decimal(6,2) NOT NULL DEFAULT 0.00 COMMENT 'token降幅百分比',
  variable_count    int          NOT NULL DEFAULT 0 COMMENT '模板变量个数',
  contract_ok       tinyint      NOT NULL DEFAULT 1 COMMENT '契约是否通过: 1通过/0失败',
  injected_tokens   int          NOT NULL DEFAULT 0 COMMENT '规范注入token',
  spec_hits         int          NOT NULL DEFAULT 0 COMMENT '规范命中数',
  steps             varchar(1000) NOT NULL DEFAULT '' COMMENT '压缩步骤明细(JSON数组文本)',
  cost_ms           int          NOT NULL DEFAULT 0,
  create_by         bigint       DEFAULT NULL,
  create_time       datetime     DEFAULT CURRENT_TIMESTAMP,
  update_by         bigint       DEFAULT NULL,
  update_time       datetime     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted           tinyint      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_ctxlog_scene (scene, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='上下文压缩评测记录（V10.7）';

CREATE TABLE IF NOT EXISTS gen_spec_snippet (
  id           bigint       NOT NULL COMMENT '雪花ID',
  snippet_key  varchar(64)  NOT NULL COMMENT '规范唯一键: view-transitions/popover/dialog/...',
  title        varchar(120) NOT NULL COMMENT '规范标题',
  scene        varchar(24)  NOT NULL COMMENT '适用场景: FRONTEND/BACKEND/GENERAL',
  content      text         NOT NULL COMMENT '低token规范正文(注入用)',
  token_cost   int          NOT NULL DEFAULT 0 COMMENT '注入token成本(估算)',
  priority     int          NOT NULL DEFAULT 100 COMMENT '优先级(越小越先注入)',
  enabled      tinyint      NOT NULL DEFAULT 1 COMMENT '是否启用',
  hit_count    int          NOT NULL DEFAULT 0 COMMENT '累计命中次数',
  create_by    bigint       DEFAULT NULL,
  create_time  datetime     DEFAULT CURRENT_TIMESTAMP,
  update_by    bigint       DEFAULT NULL,
  update_time  datetime     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted      tinyint      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_specsnippet (snippet_key, deleted),
  KEY idx_specsnippet_scene (scene, enabled, priority)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='最新Web规范片段库（V10.7 热注入）';
