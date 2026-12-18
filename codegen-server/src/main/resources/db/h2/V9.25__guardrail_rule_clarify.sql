-- H2 MODE=MySQL 版本（demo 模式用），由 convert_sql_to_h2.py 自动生成
-- 原始脚本: docs/sql/V9.25__guardrail_rule_clarify.sql
-- 转换记录:

CREATE TABLE IF NOT EXISTS `gen_guardrail_rule` (
  id bigint NOT NULL,
  rule_code varchar(32) NOT NULL,
  industry varchar(32) NOT NULL,
  category varchar(20) NOT NULL,
  severity varchar(16) NOT NULL DEFAULT 'WARN',
  trigger_type varchar(20) NOT NULL DEFAULT 'KEYWORD',
  trigger_expr varchar(512) NOT NULL DEFAULT '',
  title varchar(200) NOT NULL,
  reason varchar(1000) NOT NULL DEFAULT '',
  suggestion varchar(1000) NOT NULL DEFAULT '',
  sort_no int NOT NULL DEFAULT 0,
  enabled tinyint NOT NULL DEFAULT 1,
  create_time datetime DEFAULT CURRENT_TIMESTAMP,
  update_time datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  create_by bigint DEFAULT NULL,
  update_by bigint DEFAULT NULL,
  deleted tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  CONSTRAINT `uk_guardrail_code` UNIQUE (rule_code)
);

COMMENT ON COLUMN `gen_guardrail_rule`.`id` IS '雪花ID';

COMMENT ON COLUMN `gen_guardrail_rule`.`rule_code` IS '规则编码:GOV-B01';

COMMENT ON COLUMN `gen_guardrail_rule`.`industry` IS 'gov_affairs/cm_city/agr_crop/park_park';

COMMENT ON COLUMN `gen_guardrail_rule`.`category` IS 'BLACKLIST/WHITELIST/CONFLICT/BOUNDARY/CLARIFY';

COMMENT ON COLUMN `gen_guardrail_rule`.`severity` IS 'BLOCK/WARN/INFO';

COMMENT ON COLUMN `gen_guardrail_rule`.`trigger_type` IS 'KEYWORD/MISSING/COMBO/ANSWER/CLARIFY';

COMMENT ON COLUMN `gen_guardrail_rule`.`trigger_expr` IS '触发表达式:关键词用|分隔;其余为JSON';

COMMENT ON COLUMN `gen_guardrail_rule`.`title` IS '规则标题';

COMMENT ON COLUMN `gen_guardrail_rule`.`reason` IS '为什么拦（命中解释）';

COMMENT ON COLUMN `gen_guardrail_rule`.`suggestion` IS '怎么做才对（修正建议）';

COMMENT ON COLUMN `gen_guardrail_rule`.`sort_no` IS '展示排序';

COMMENT ON COLUMN `gen_guardrail_rule`.`enabled` IS '0停用 1启用';

CREATE TABLE IF NOT EXISTS `gen_clarify_question` (
  id bigint NOT NULL,
  question_code varchar(64) NOT NULL,
  industry varchar(32) NOT NULL DEFAULT '',
  sort_no int NOT NULL DEFAULT 0,
  question varchar(500) NOT NULL,
  options_json varchar(1000) NOT NULL DEFAULT '',
  hint varchar(500) NOT NULL DEFAULT '',
  enabled tinyint NOT NULL DEFAULT 1,
  create_time datetime DEFAULT CURRENT_TIMESTAMP,
  update_time datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  create_by bigint DEFAULT NULL,
  update_by bigint DEFAULT NULL,
  deleted tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  CONSTRAINT `uk_clarify_question_code` UNIQUE (question_code)
);

COMMENT ON COLUMN `gen_clarify_question`.`id` IS '雪花ID';

COMMENT ON COLUMN `gen_clarify_question`.`question_code` IS '问题码(答复幂等键)';

COMMENT ON COLUMN `gen_clarify_question`.`industry` IS '空串=通用;否则行业key';

COMMENT ON COLUMN `gen_clarify_question`.`sort_no` IS '提问顺序(通用1-4,行业5)';

COMMENT ON COLUMN `gen_clarify_question`.`question` IS '问题文本';

COMMENT ON COLUMN `gen_clarify_question`.`options_json` IS '选项JSON数组;空=自由文本';

COMMENT ON COLUMN `gen_clarify_question`.`hint` IS '为什么问这个问题';

COMMENT ON COLUMN `gen_clarify_question`.`enabled` IS '0停用 1启用';

CREATE TABLE IF NOT EXISTS `gen_clarify_session` (
  id bigint NOT NULL,
  project_id bigint NOT NULL,
  industry varchar(32) NOT NULL,
  system_name varchar(200) NOT NULL,
  system_desc text,
  module_names text,
  answers_json text,
  hits_json text,
  overridden_codes varchar(1000) NOT NULL DEFAULT '',
  advanced_mode tinyint NOT NULL DEFAULT 0,
  question_index int NOT NULL DEFAULT 0,
  status varchar(20) NOT NULL DEFAULT 'CLARIFYING',
  spec_id bigint DEFAULT NULL,
  create_time datetime DEFAULT CURRENT_TIMESTAMP,
  update_time datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  create_by bigint DEFAULT NULL,
  update_by bigint DEFAULT NULL,
  deleted tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (id)
);

CREATE INDEX IF NOT EXISTS `idx_clarify_session_project` ON `gen_clarify_session` (project_id, status);

COMMENT ON COLUMN `gen_clarify_session`.`id` IS '雪花ID';

COMMENT ON COLUMN `gen_clarify_session`.`project_id` IS '项目ID(sys_project.id)';

COMMENT ON COLUMN `gen_clarify_session`.`industry` IS '行业key';

COMMENT ON COLUMN `gen_clarify_session`.`system_name` IS '系统名称';

COMMENT ON COLUMN `gen_clarify_session`.`system_desc` IS '系统描述';

COMMENT ON COLUMN `gen_clarify_session`.`module_names` IS '候选模块JSON数组';

COMMENT ON COLUMN `gen_clarify_session`.`answers_json` IS '问答JSON:{questionCode:answer}';

COMMENT ON COLUMN `gen_clarify_session`.`hits_json` IS '命中记录JSON:[{ruleCode,severity,...}]';

COMMENT ON COLUMN `gen_clarify_session`.`overridden_codes` IS '高级模式显式忽略的规则码';

COMMENT ON COLUMN `gen_clarify_session`.`advanced_mode` IS '0标准 1高级(可忽略BLOCK)';

COMMENT ON COLUMN `gen_clarify_session`.`question_index` IS '当前问到第几题(0-based)';

COMMENT ON COLUMN `gen_clarify_session`.`status` IS 'CLARIFYING/READY/CONFIRMED/ABANDONED';

COMMENT ON COLUMN `gen_clarify_session`.`spec_id` IS '确认后写入的SPEC工件ID';
