-- H2 MODE=MySQL 版本（demo 模式用），由 convert_sql_to_h2.py 自动生成
-- 原始脚本: docs/sql/V9.34__model_route.sql
-- 转换记录:

CREATE TABLE IF NOT EXISTS `gen_model_provider` (
  id BIGINT NOT NULL,
  provider_code VARCHAR(64) NOT NULL,
  provider_name VARCHAR(128) NOT NULL,
  provider_type VARCHAR(16) NOT NULL,
  base_url VARCHAR(255) NULL,
  model_name VARCHAR(128) NULL,
  api_key VARCHAR(255) NULL,
  timeout_seconds INT NOT NULL DEFAULT 600,
  price_input_per_k DECIMAL(12,6) NOT NULL DEFAULT 0,
  price_output_per_k DECIMAL(12,6) NOT NULL DEFAULT 0,
  priority INT NOT NULL DEFAULT 100,
  health_status VARCHAR(16) NOT NULL DEFAULT 'UNKNOWN',
  last_check_time DATETIME NULL,
  enabled TINYINT NOT NULL DEFAULT 1,
  deleted TINYINT NOT NULL DEFAULT 0,
  create_by BIGINT NULL,
  create_time DATETIME NULL,
  update_by BIGINT NULL,
  update_time DATETIME NULL,
  PRIMARY KEY (id),
  CONSTRAINT `uk_provider_code` UNIQUE (provider_code)
);

COMMENT ON TABLE `gen_model_provider` IS '模型提供方配置';

COMMENT ON COLUMN `gen_model_provider`.`id` IS '主键';

COMMENT ON COLUMN `gen_model_provider`.`provider_code` IS '唯一编码：local-ollama / cloud-openai';

COMMENT ON COLUMN `gen_model_provider`.`provider_name` IS '中文显示名';

COMMENT ON COLUMN `gen_model_provider`.`provider_type` IS 'LOCAL / CLOUD';

COMMENT ON COLUMN `gen_model_provider`.`base_url` IS 'OpenAI 兼容端点根';

COMMENT ON COLUMN `gen_model_provider`.`model_name` IS '模型名';

COMMENT ON COLUMN `gen_model_provider`.`api_key` IS '密钥（只写不回显）';

COMMENT ON COLUMN `gen_model_provider`.`price_input_per_k` IS '输入单价/千token';

COMMENT ON COLUMN `gen_model_provider`.`price_output_per_k` IS '输出单价/千token';

COMMENT ON COLUMN `gen_model_provider`.`priority` IS '数字小者优先';

COMMENT ON COLUMN `gen_model_provider`.`health_status` IS 'UNKNOWN/HEALTHY/UNHEALTHY';

CREATE TABLE IF NOT EXISTS `gen_model_route_policy` (
  id BIGINT NOT NULL,
  project_id BIGINT NOT NULL,
  mode VARCHAR(16) NOT NULL DEFAULT 'AUTO',
  is_sensitive TINYINT NOT NULL DEFAULT 0,
  fallback_provider VARCHAR(64) NULL,
  daily_token_budget BIGINT NOT NULL DEFAULT 0,
  enabled TINYINT NOT NULL DEFAULT 1,
  deleted TINYINT NOT NULL DEFAULT 0,
  create_by BIGINT NULL,
  create_time DATETIME NULL,
  update_by BIGINT NULL,
  update_time DATETIME NULL,
  primary_provider VARCHAR(64) NULL COMMENT '主 providerCode',
  PRIMARY KEY (id),
  CONSTRAINT `uk_project` UNIQUE (project_id)
);

COMMENT ON TABLE `gen_model_route_policy` IS '项目模型路由策略';

COMMENT ON COLUMN `gen_model_route_policy`.`id` IS '主键';

COMMENT ON COLUMN `gen_model_route_policy`.`project_id` IS '项目ID';

COMMENT ON COLUMN `gen_model_route_policy`.`mode` IS 'AUTO/LOCAL_ONLY/CLOUD_ONLY';

COMMENT ON COLUMN `gen_model_route_policy`.`is_sensitive` IS '1=敏感（强制本地）';

COMMENT ON COLUMN `gen_model_route_policy`.`fallback_provider` IS '备选 providerCode';

COMMENT ON COLUMN `gen_model_route_policy`.`daily_token_budget` IS '日token预算（0=不限）';

CREATE TABLE IF NOT EXISTS `gen_model_route_log` (
  id BIGINT NOT NULL,
  project_id BIGINT NULL,
  task_type VARCHAR(64) NULL,
  selected_provider VARCHAR(64) NULL,
  provider_type VARCHAR(16) NULL,
  candidates VARCHAR(500) NULL,
  fallback_from VARCHAR(64) NULL,
  prompt_tokens INT NOT NULL DEFAULT 0,
  completion_tokens INT NOT NULL DEFAULT 0,
  token_estimated TINYINT NOT NULL DEFAULT 0,
  cost DECIMAL(12,6) NOT NULL DEFAULT 0,
  outbound TINYINT NOT NULL DEFAULT 0,
  success TINYINT NOT NULL DEFAULT 1,
  latency_ms INT NOT NULL DEFAULT 0,
  budget_exceeded TINYINT NOT NULL DEFAULT 0,
  overridden TINYINT NOT NULL DEFAULT 0,
  deleted TINYINT NOT NULL DEFAULT 0,
  create_by BIGINT NULL,
  create_time DATETIME NULL,
  update_by BIGINT NULL,
  update_time DATETIME NULL,
  PRIMARY KEY (id)
);

CREATE INDEX IF NOT EXISTS `idx_project_time` ON `gen_model_route_log` (project_id, create_time);

CREATE INDEX IF NOT EXISTS `idx_provider_time` ON `gen_model_route_log` (selected_provider, create_time);

COMMENT ON TABLE `gen_model_route_log` IS '模型路由决策日志';

COMMENT ON COLUMN `gen_model_route_log`.`id` IS '主键';

COMMENT ON COLUMN `gen_model_route_log`.`project_id` IS '项目ID';

COMMENT ON COLUMN `gen_model_route_log`.`task_type` IS 'modeling/modules/seed等';

COMMENT ON COLUMN `gen_model_route_log`.`selected_provider` IS '选中 providerCode';

COMMENT ON COLUMN `gen_model_route_log`.`provider_type` IS 'LOCAL/CLOUD';

COMMENT ON COLUMN `gen_model_route_log`.`candidates` IS '候选集+决策理由链';

COMMENT ON COLUMN `gen_model_route_log`.`fallback_from` IS '从哪个provider切换';

COMMENT ON COLUMN `gen_model_route_log`.`token_estimated` IS '1=token为估算';

COMMENT ON COLUMN `gen_model_route_log`.`cost` IS '本次成本';

COMMENT ON COLUMN `gen_model_route_log`.`outbound` IS '1=数据出内网';

COMMENT ON COLUMN `gen_model_route_log`.`overridden` IS '1=敏感项目策略被强制覆盖';
