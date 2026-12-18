-- V10.6 可治理记忆层：写入白名单策略 / 记忆审计日志 / 清理验证记录
-- 依赖：V9.32__memory.sql（gen_memory_item / gen_memory_recall_log）先执行
-- 幂等：CREATE TABLE IF NOT EXISTS；雪花 ID；审计列齐全；deleted 逻辑删除

CREATE TABLE IF NOT EXISTS gen_memory_policy (
  id          bigint       NOT NULL COMMENT '雪花ID',
  project_id  bigint       NOT NULL DEFAULT 0 COMMENT '0=全局默认；>0=项目级覆盖',
  source_type varchar(32)  NOT NULL COMMENT '采集来源: CONSTITUTION/GATE_REPORT/INSPECT_SIGN/RELEASE_CHAIN/MANUAL',
  allowed     tinyint      NOT NULL DEFAULT 0 COMMENT '是否允许写入记忆: 1允许/0拒绝(fail-closed)',
  scope_desc  varchar(300) NOT NULL DEFAULT '' COMMENT '采集范围声明(来源表/目录/入口)',
  reason      varchar(300) NOT NULL DEFAULT '' COMMENT '允许/拒绝理由',
  create_by   bigint       DEFAULT NULL,
  create_time datetime     DEFAULT CURRENT_TIMESTAMP,
  update_by   bigint       DEFAULT NULL,
  update_time datetime     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted     tinyint      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mempolicy (project_id, source_type, deleted),
  KEY idx_mempolicy_project (project_id, allowed)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='记忆写入白名单策略（默认拒绝）';

CREATE TABLE IF NOT EXISTS gen_memory_audit_log (
  id          bigint       NOT NULL COMMENT '雪花ID',
  project_id  bigint       NOT NULL DEFAULT 0 COMMENT '所属项目',
  action      varchar(24)  NOT NULL COMMENT 'CAPTURE/CREATE/UPDATE/TOGGLE/DELETE/RECALL/PURGE/VERIFY/POLICY_SAVE/DENY',
  target_type varchar(16)  NOT NULL DEFAULT '' COMMENT 'ITEM/SOURCE/POLICY/QUERY',
  target_id   varchar(64)  NOT NULL DEFAULT '' COMMENT '目标标识(条目ID/来源/查询摘要)',
  source_type varchar(32)  NOT NULL DEFAULT '' COMMENT '来源类型(写入类审计)',
  result      varchar(16)  NOT NULL DEFAULT 'OK' COMMENT 'OK/DENY/FAIL/CLEARED/LEAKED',
  detail      varchar(500) NOT NULL DEFAULT '' COMMENT '可追溯说明',
  create_by   bigint       DEFAULT NULL,
  create_time datetime     DEFAULT CURRENT_TIMESTAMP,
  update_by   bigint       DEFAULT NULL,
  update_time datetime     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted     tinyint      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_memaudit_proj_time (project_id, create_time),
  KEY idx_memaudit_action (action, result)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='记忆审计日志（写入/读取/拒绝可追溯）';

CREATE TABLE IF NOT EXISTS gen_memory_purge_record (
  id              bigint       NOT NULL COMMENT '雪花ID',
  project_id      bigint       NOT NULL COMMENT '所属项目',
  scope           varchar(16)  NOT NULL COMMENT 'IDS/LAYER/KEYWORD',
  scope_value     varchar(200) NOT NULL DEFAULT '' COMMENT '清理范围取值',
  reason          varchar(300) NOT NULL DEFAULT '' COMMENT '删除原因',
  purged_count    int          NOT NULL DEFAULT 0 COMMENT '实际物理删除条数',
  target_count    int          NOT NULL DEFAULT 0 COMMENT '清理前命中条数',
  remaining_count int          NOT NULL DEFAULT 0 COMMENT '清理后按ID复查仍存在条数',
  recall_hits     int          NOT NULL DEFAULT 0 COMMENT '清理后同查询召回命中数',
  leaked_ids      varchar(500) NOT NULL DEFAULT '' COMMENT '泄漏ID(应为空)',
  verify_query    varchar(500) NOT NULL DEFAULT '' COMMENT '删除后验证用召回查询',
  verdict         varchar(16)  NOT NULL DEFAULT 'CLEARED' COMMENT 'CLEARED/LEAKED',
  cost_ms         int          NOT NULL DEFAULT 0,
  create_by       bigint       DEFAULT NULL,
  create_time     datetime     DEFAULT CURRENT_TIMESTAMP,
  update_by       bigint       DEFAULT NULL,
  update_time     datetime     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted         tinyint      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_mempurge_proj (project_id, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='记忆清理与清空验证记录';
