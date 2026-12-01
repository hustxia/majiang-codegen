-- V9.34 本地模型路由与降本：provider / 项目策略 / 路由决策日志
-- 规划：代码生成器三版本规划-日期版.md V7.30 M3.2（第 9 期）
-- 幂等约定（坑库 N+20）：CREATE TABLE IF NOT EXISTS；种子 INSERT IGNORE

CREATE TABLE IF NOT EXISTS gen_model_provider (
  id                    BIGINT       NOT NULL COMMENT '主键',
  provider_code         VARCHAR(64)  NOT NULL COMMENT '唯一编码：local-ollama / cloud-openai',
  provider_name         VARCHAR(128) NOT NULL COMMENT '中文显示名',
  provider_type         VARCHAR(16)  NOT NULL COMMENT 'LOCAL / CLOUD',
  base_url              VARCHAR(255) NULL COMMENT 'OpenAI 兼容端点根',
  model_name            VARCHAR(128) NULL COMMENT '模型名',
  api_key               VARCHAR(255) NULL COMMENT '密钥（只写不回显）',
  timeout_seconds       INT          NOT NULL DEFAULT 600,
  price_input_per_k     DECIMAL(12,6) NOT NULL DEFAULT 0 COMMENT '输入单价/千token',
  price_output_per_k    DECIMAL(12,6) NOT NULL DEFAULT 0 COMMENT '输出单价/千token',
  priority              INT          NOT NULL DEFAULT 100 COMMENT '数字小者优先',
  health_status         VARCHAR(16)  NOT NULL DEFAULT 'UNKNOWN' COMMENT 'UNKNOWN/HEALTHY/UNHEALTHY',
  last_check_time       DATETIME     NULL,
  enabled               TINYINT      NOT NULL DEFAULT 1,
  deleted               TINYINT      NOT NULL DEFAULT 0,
  create_by             BIGINT       NULL,
  create_time           DATETIME     NULL,
  update_by             BIGINT       NULL,
  update_time           DATETIME     NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_provider_code (provider_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='模型提供方配置';

CREATE TABLE IF NOT EXISTS gen_model_route_policy (
  id                    BIGINT       NOT NULL COMMENT '主键',
  project_id            BIGINT       NOT NULL COMMENT '项目ID',
  mode                  VARCHAR(16)  NOT NULL DEFAULT 'AUTO' COMMENT 'AUTO/LOCAL_ONLY/CLOUD_ONLY',
  is_sensitive          TINYINT      NOT NULL DEFAULT 0 COMMENT '1=敏感（强制本地）',
  primary_provider      VARCHAR(64)  NULL COMMENT '主 providerCode',
  fallback_provider     VARCHAR(64)  NULL COMMENT '备选 providerCode',
  daily_token_budget    BIGINT       NOT NULL DEFAULT 0 COMMENT '日token预算（0=不限）',
  enabled               TINYINT      NOT NULL DEFAULT 1,
  deleted               TINYINT      NOT NULL DEFAULT 0,
  create_by             BIGINT       NULL,
  create_time           DATETIME     NULL,
  update_by             BIGINT       NULL,
  update_time           DATETIME     NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_project (project_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='项目模型路由策略';

CREATE TABLE IF NOT EXISTS gen_model_route_log (
  id                    BIGINT       NOT NULL COMMENT '主键',
  project_id            BIGINT       NULL COMMENT '项目ID',
  task_type             VARCHAR(64)  NULL COMMENT 'modeling/modules/seed等',
  selected_provider     VARCHAR(64)  NULL COMMENT '选中 providerCode',
  provider_type         VARCHAR(16)  NULL COMMENT 'LOCAL/CLOUD',
  candidates            VARCHAR(500) NULL COMMENT '候选集+决策理由链',
  fallback_from         VARCHAR(64)  NULL COMMENT '从哪个provider切换',
  prompt_tokens         INT          NOT NULL DEFAULT 0,
  completion_tokens     INT          NOT NULL DEFAULT 0,
  token_estimated       TINYINT      NOT NULL DEFAULT 0 COMMENT '1=token为估算',
  cost                  DECIMAL(12,6) NOT NULL DEFAULT 0 COMMENT '本次成本',
  outbound              TINYINT      NOT NULL DEFAULT 0 COMMENT '1=数据出内网',
  success               TINYINT      NOT NULL DEFAULT 1,
  latency_ms            INT          NOT NULL DEFAULT 0,
  budget_exceeded       TINYINT      NOT NULL DEFAULT 0,
  overridden            TINYINT      NOT NULL DEFAULT 0 COMMENT '1=敏感项目策略被强制覆盖',
  deleted               TINYINT      NOT NULL DEFAULT 0,
  create_by             BIGINT       NULL,
  create_time           DATETIME     NULL,
  update_by             BIGINT       NULL,
  update_time           DATETIME     NULL,
  PRIMARY KEY (id),
  KEY idx_project_time (project_id, create_time),
  KEY idx_provider_time (selected_provider, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='模型路由决策日志';
