-- V7.30 M3.1 跨会话生成记忆：记忆条目 / 召回日志
-- 幂等：CREATE TABLE IF NOT EXISTS；审计列齐全（坑 N+13）

CREATE TABLE IF NOT EXISTS gen_memory_item (
  id            bigint       NOT NULL COMMENT '雪花ID',
  project_id    bigint       NOT NULL COMMENT '所属项目',
  layer         varchar(16)  NOT NULL DEFAULT 'FACT' COMMENT 'WORKING/FACT/EPISODE',
  kind          varchar(32)  NOT NULL DEFAULT 'MANUAL' COMMENT 'CONSTITUTION_SLICE/GATE_ISSUE/INSPECT_SIGN/RELEASE_SIGN/MANUAL',
  title         varchar(200) NOT NULL DEFAULT '' COMMENT '记忆标题',
  content_md    varchar(4000) NOT NULL DEFAULT '' COMMENT '记忆正文(Markdown)',
  tags          varchar(500) NOT NULL DEFAULT '' COMMENT '逗号分隔标签',
  source_type   varchar(32)  NOT NULL DEFAULT '' COMMENT '源类型/空=手工',
  source_id     bigint       NOT NULL DEFAULT 0 COMMENT '源记录ID/0=手工',
  slice_key     varchar(128) NOT NULL DEFAULT '' COMMENT '切片键(段落标题)',
  weight        decimal(4,3) NOT NULL DEFAULT 1.000 COMMENT '基础权重',
  status        varchar(16)  NOT NULL DEFAULT 'ENABLED' COMMENT 'ENABLED/DISABLED',
  expire_time   datetime     DEFAULT NULL COMMENT 'WORKING 层过期时间',
  hit_count     int          NOT NULL DEFAULT 0 COMMENT '被召回次数',
  last_hit_time datetime     DEFAULT NULL COMMENT '最近召回时间',
  create_by     bigint       DEFAULT NULL,
  create_time   datetime     DEFAULT CURRENT_TIMESTAMP,
  update_by     bigint       DEFAULT NULL,
  update_time   datetime     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted       tinyint      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mem_source (project_id, source_type, source_id, slice_key, deleted),
  KEY idx_mem_proj_layer (project_id, layer, status, deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='跨会话生成记忆条目';

CREATE TABLE IF NOT EXISTS gen_memory_recall_log (
  id            bigint       NOT NULL COMMENT '雪花ID',
  project_id    bigint       NOT NULL COMMENT '所属项目',
  query_text    varchar(500) NOT NULL DEFAULT '' COMMENT '召回查询',
  layers        varchar(64)  NOT NULL DEFAULT '' COMMENT '限定层/空=全部',
  top_k         int          NOT NULL DEFAULT 5,
  min_score     decimal(4,3) NOT NULL DEFAULT 0.300,
  hit_count     int          NOT NULL DEFAULT 0,
  top_score     decimal(6,4) NOT NULL DEFAULT 0.0000,
  cost_ms       int          NOT NULL DEFAULT 0,
  hit_ids       varchar(500) NOT NULL DEFAULT '' COMMENT '命中ID(逗号分隔)',
  create_by     bigint       DEFAULT NULL,
  create_time   datetime     DEFAULT CURRENT_TIMESTAMP,
  update_by     bigint       DEFAULT NULL,
  update_time   datetime     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted       tinyint      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_memlog_proj (project_id, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='记忆召回日志';
