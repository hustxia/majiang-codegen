-- V10.10 供应链安全：SBOM / SBOM组件 / 依赖门禁结果
-- 幂等：CREATE TABLE IF NOT EXISTS；雪花 ID；审计列齐全；deleted 逻辑删除；utf8mb4

CREATE TABLE IF NOT EXISTS gen_sbom (
  id            bigint       NOT NULL COMMENT '雪花ID',
  project_id    bigint       NOT NULL DEFAULT 0 COMMENT '所属项目',
  project_name  varchar(120) NOT NULL DEFAULT '' COMMENT '工程名',
  format        varchar(24)  NOT NULL DEFAULT 'CUSTOM-JSON' COMMENT 'SBOM格式标记',
  component_cnt int          NOT NULL DEFAULT 0 COMMENT '组件数',
  digest        varchar(64)  NOT NULL DEFAULT '' COMMENT 'SBOM内容摘要(SHA-256,64位)',
  scan_id       bigint       NOT NULL DEFAULT 0 COMMENT '关联扫描门禁ID',
  create_by     bigint       DEFAULT NULL,
  create_time   datetime     DEFAULT CURRENT_TIMESTAMP,
  update_by     bigint       DEFAULT NULL,
  update_time   datetime     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted       tinyint      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_sbom_proj (project_id, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='生成工程SBOM（V10.10）';

CREATE TABLE IF NOT EXISTS gen_sbom_component (
  id         bigint       NOT NULL COMMENT '雪花ID',
  sbom_id    bigint       NOT NULL COMMENT '所属SBOM',
  name       varchar(120) NOT NULL COMMENT '组件名',
  version    varchar(60)  NOT NULL DEFAULT '' COMMENT '版本',
  purl       varchar(200) NOT NULL DEFAULT '' COMMENT '包URL(purl)',
  license    varchar(80)  NOT NULL DEFAULT '' COMMENT '许可证(可空)',
  risk       varchar(16)  NOT NULL DEFAULT 'UNKNOWN' COMMENT '风险: CLEAR/CRITICAL/HIGH/MEDIUM/LOW/UNKNOWN',
  create_by  bigint       DEFAULT NULL,
  create_time datetime    DEFAULT CURRENT_TIMESTAMP,
  update_by  bigint       DEFAULT NULL,
  update_time datetime    DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted    tinyint      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_sbomcomp_sid (sbom_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='SBOM组件清单（V10.10）';

CREATE TABLE IF NOT EXISTS gen_supply_gate (
  id            bigint       NOT NULL COMMENT '雪花ID',
  project_id    bigint       NOT NULL DEFAULT 0 COMMENT '所属项目',
  project_name  varchar(120) NOT NULL DEFAULT '' COMMENT '工程名',
  component_cnt int          NOT NULL DEFAULT 0 COMMENT '组件数',
  sbom_id       bigint       NOT NULL DEFAULT 0 COMMENT '关联SBOM ID',
  vuln_critical int          NOT NULL DEFAULT 0 COMMENT 'CRITICAL漏洞数',
  vuln_high     int          NOT NULL DEFAULT 0 COMMENT 'HIGH漏洞数',
  vuln_warn     int          NOT NULL DEFAULT 0 COMMENT 'MEDIUM/LOW漏洞数',
  secret_hits   int          NOT NULL DEFAULT 0 COMMENT '硬编码密钥命中数',
  waived_count  int          NOT NULL DEFAULT 0 COMMENT '已申诉数',
  verdict       varchar(16)  NOT NULL DEFAULT 'PASS' COMMENT 'PASS/WARN/BLOCK',
  findings_json text         NOT NULL COMMENT '发现明细(JSON数组: 漏洞/密钥/定位)',
  cost_ms       int          NOT NULL DEFAULT 0,
  create_by     bigint       DEFAULT NULL,
  create_time   datetime     DEFAULT CURRENT_TIMESTAMP,
  update_by     bigint       DEFAULT NULL,
  update_time   datetime     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted       tinyint      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_supplygate_proj (project_id, create_time),
  KEY idx_supplygate_verdict (verdict)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='供应链依赖门禁结果（V10.10）';
