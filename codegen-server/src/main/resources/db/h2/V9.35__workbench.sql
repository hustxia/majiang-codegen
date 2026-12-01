-- H2 MODE=MySQL 版本（demo 模式用），由 convert_sql_to_h2.py 自动生成
-- 原始脚本: docs/sql/V9.35__workbench.sql
-- 转换记录:

CREATE TABLE IF NOT EXISTS `gen_workbench_run` (
  id bigint NOT NULL,
  run_no varchar(32) NOT NULL DEFAULT '',
  run_name varchar(128) NOT NULL DEFAULT '',
  project_id bigint NOT NULL,
  pipeline_id bigint DEFAULT NULL,
  spec_id bigint DEFAULT NULL,
  table_ids varchar(1000) NOT NULL DEFAULT '',
  inspect_json varchar(2000) NOT NULL DEFAULT '',
  current_stage varchar(20) NOT NULL DEFAULT '',
  status varchar(20) NOT NULL DEFAULT 'INIT',
  guardrail_status varchar(16) NOT NULL DEFAULT '',
  guardrail_hits int NOT NULL DEFAULT 0,
  gate_report_id bigint DEFAULT NULL,
  gate_blocker int NOT NULL DEFAULT 0,
  gate_remark varchar(500) NOT NULL DEFAULT '',
  inspect_task_id bigint DEFAULT NULL,
  inspect_status varchar(16) NOT NULL DEFAULT '',
  converge_report_id bigint DEFAULT NULL,
  converge_status varchar(16) NOT NULL DEFAULT '',
  signature_id bigint DEFAULT NULL,
  man_day_used int DEFAULT NULL,
  last_msg varchar(500) NOT NULL DEFAULT '',
  create_by bigint DEFAULT NULL,
  create_time datetime DEFAULT CURRENT_TIMESTAMP,
  update_by bigint DEFAULT NULL,
  update_time datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (id)
);

CREATE INDEX IF NOT EXISTS `idx_wb_project` ON `gen_workbench_run` (project_id);

CREATE INDEX IF NOT EXISTS `idx_wb_status` ON `gen_workbench_run` (status);

COMMENT ON TABLE `gen_workbench_run` IS 'AI生成工作台编排运行头（M3.3）';

COMMENT ON COLUMN `gen_workbench_run`.`id` IS '雪花ID';

COMMENT ON COLUMN `gen_workbench_run`.`run_no` IS '运行号 WB+时间戳';

COMMENT ON COLUMN `gen_workbench_run`.`run_name` IS '运行名称';

COMMENT ON COLUMN `gen_workbench_run`.`project_id` IS 'sys_project.id';

COMMENT ON COLUMN `gen_workbench_run`.`pipeline_id` IS 'gen_pipeline.id 可选关联';

COMMENT ON COLUMN `gen_workbench_run`.`spec_id` IS 'gen_spec_artifact.id 可选关联';

COMMENT ON COLUMN `gen_workbench_run`.`table_ids` IS '门禁扫描表ID清单，逗号分隔';

COMMENT ON COLUMN `gen_workbench_run`.`inspect_json` IS '巡检参数JSON(baseUrl/pages/threshold等)';

COMMENT ON COLUMN `gen_workbench_run`.`current_stage` IS '当前阶段 key';

COMMENT ON COLUMN `gen_workbench_run`.`status` IS 'INIT/RUNNING/WAIT_GUARD/WAIT_GATE/WAIT_SIGN/SUCCESS/FAILED/STOPPED';

COMMENT ON COLUMN `gen_workbench_run`.`guardrail_status` IS '护栏卡点 PASS/CONFIRMED/空';

COMMENT ON COLUMN `gen_workbench_run`.`guardrail_hits` IS '护栏命中数';

COMMENT ON COLUMN `gen_workbench_run`.`gate_report_id` IS 'gen_quality_report.id';

COMMENT ON COLUMN `gen_workbench_run`.`gate_blocker` IS '门禁 BLOCKER 数';

COMMENT ON COLUMN `gen_workbench_run`.`gate_remark` IS '人工放行备注';

COMMENT ON COLUMN `gen_workbench_run`.`inspect_task_id` IS 'gen_inspect_task.id';

COMMENT ON COLUMN `gen_workbench_run`.`inspect_status` IS '巡检卡点 PASS/FAIL/PENDING';

COMMENT ON COLUMN `gen_workbench_run`.`converge_report_id` IS 'gen_converge_report.id';

COMMENT ON COLUMN `gen_workbench_run`.`converge_status` IS '对账 CONVERGED/CONFLICT/SKIPPED';

COMMENT ON COLUMN `gen_workbench_run`.`signature_id` IS 'gen_inspect_signature.id';

COMMENT ON COLUMN `gen_workbench_run`.`man_day_used` IS '本次交付人日（复用率计算，可空）';

COMMENT ON COLUMN `gen_workbench_run`.`last_msg` IS '最近一次阶段回显';

CREATE TABLE IF NOT EXISTS `gen_workbench_stage` (
  id bigint NOT NULL,
  run_id bigint NOT NULL,
  stage_key varchar(20) NOT NULL DEFAULT '',
  stage_name varchar(64) NOT NULL DEFAULT '',
  stage_order int NOT NULL DEFAULT 1,
  is_human_gate tinyint NOT NULL DEFAULT 0,
  status varchar(16) NOT NULL DEFAULT 'PENDING',
  message varchar(500) NOT NULL DEFAULT '',
  ref_id bigint DEFAULT NULL,
  ref_desc varchar(200) NOT NULL DEFAULT '',
  duration_ms bigint DEFAULT NULL,
  started_at datetime DEFAULT NULL,
  finished_at datetime DEFAULT NULL,
  create_by bigint DEFAULT NULL,
  create_time datetime DEFAULT CURRENT_TIMESTAMP,
  update_by bigint DEFAULT NULL,
  update_time datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (id)
);

CREATE INDEX IF NOT EXISTS `idx_wbs_run` ON `gen_workbench_stage` (run_id);

COMMENT ON TABLE `gen_workbench_stage` IS 'AI生成工作台编排阶段明细';

COMMENT ON COLUMN `gen_workbench_stage`.`id` IS '雪花ID';

COMMENT ON COLUMN `gen_workbench_stage`.`run_id` IS 'gen_workbench_run.id';

COMMENT ON COLUMN `gen_workbench_stage`.`stage_key` IS 'SPEC/GUARDRAIL/GENERATE/POLISH/GATE/INSPECT/CONVERGE/SIGN';

COMMENT ON COLUMN `gen_workbench_stage`.`stage_name` IS '阶段中文名';

COMMENT ON COLUMN `gen_workbench_stage`.`stage_order` IS '顺序 1-8';

COMMENT ON COLUMN `gen_workbench_stage`.`is_human_gate` IS '人工卡点 1=是';

COMMENT ON COLUMN `gen_workbench_stage`.`status` IS 'PENDING/RUNNING/WAIT_HUMAN/PASS/FAIL/SKIPPED';

COMMENT ON COLUMN `gen_workbench_stage`.`message` IS '结果/原因摘要';

COMMENT ON COLUMN `gen_workbench_stage`.`ref_id` IS '引用产物id(报告/任务/签名)';

COMMENT ON COLUMN `gen_workbench_stage`.`ref_desc` IS '引用产物描述';

COMMENT ON COLUMN `gen_workbench_stage`.`duration_ms` IS '耗时毫秒';

CREATE TABLE IF NOT EXISTS `gen_review_comment` (
  id bigint NOT NULL,
  run_id bigint NOT NULL,
  module_name varchar(64) NOT NULL DEFAULT '',
  author_name varchar(64) NOT NULL DEFAULT '',
  author_role varchar(20) NOT NULL DEFAULT 'REVIEWER',
  quote_file varchar(200) NOT NULL DEFAULT '',
  quote_snippet varchar(1000) NOT NULL DEFAULT '',
  content varchar(2000) NOT NULL DEFAULT '',
  mentions varchar(500) NOT NULL DEFAULT '',
  status varchar(16) NOT NULL DEFAULT 'OPEN',
  agent_reply varchar(2000) NOT NULL DEFAULT '',
  sent_at datetime DEFAULT NULL,
  create_by bigint DEFAULT NULL,
  create_time datetime DEFAULT CURRENT_TIMESTAMP,
  update_by bigint DEFAULT NULL,
  update_time datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (id)
);

CREATE INDEX IF NOT EXISTS `idx_rc_run` ON `gen_review_comment` (run_id);

CREATE INDEX IF NOT EXISTS `idx_rc_status` ON `gen_review_comment` (status);

COMMENT ON TABLE `gen_review_comment` IS '团队协作评审评论';

COMMENT ON COLUMN `gen_review_comment`.`id` IS '雪花ID';

COMMENT ON COLUMN `gen_review_comment`.`run_id` IS 'gen_workbench_run.id';

COMMENT ON COLUMN `gen_review_comment`.`module_name` IS '所属模块';

COMMENT ON COLUMN `gen_review_comment`.`author_name` IS '评论人';

COMMENT ON COLUMN `gen_review_comment`.`author_role` IS 'OWNER/REVIEWER/DEV/AGENT';

COMMENT ON COLUMN `gen_review_comment`.`quote_file` IS '行级引用文件';

COMMENT ON COLUMN `gen_review_comment`.`quote_snippet` IS '引用代码片段';

COMMENT ON COLUMN `gen_review_comment`.`content` IS '评论内容';

COMMENT ON COLUMN `gen_review_comment`.`mentions` IS '@的人，逗号分隔';

COMMENT ON COLUMN `gen_review_comment`.`status` IS 'OPEN/SENT/RESOLVED';

COMMENT ON COLUMN `gen_review_comment`.`agent_reply` IS '回发 Agent 后的反馈摘要';

COMMENT ON COLUMN `gen_review_comment`.`sent_at` IS '回发时间';

CREATE TABLE IF NOT EXISTS `gen_team_member` (
  id bigint NOT NULL,
  member_name varchar(64) NOT NULL DEFAULT '',
  role_code varchar(20) NOT NULL DEFAULT 'DEV',
  perm_summary varchar(200) NOT NULL DEFAULT '',
  activity_desc varchar(200) NOT NULL DEFAULT '',
  status tinyint NOT NULL DEFAULT 1,
  create_by bigint DEFAULT NULL,
  create_time datetime DEFAULT CURRENT_TIMESTAMP,
  update_by bigint DEFAULT NULL,
  update_time datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (id)
);

COMMENT ON TABLE `gen_team_member` IS '工作台团队成员';

COMMENT ON COLUMN `gen_team_member`.`id` IS '雪花ID';

COMMENT ON COLUMN `gen_team_member`.`member_name` IS '成员名';

COMMENT ON COLUMN `gen_team_member`.`role_code` IS 'OWNER/REVIEWER/DEV';

COMMENT ON COLUMN `gen_team_member`.`perm_summary` IS '权限摘要';

COMMENT ON COLUMN `gen_team_member`.`activity_desc` IS '本月活动描述';

COMMENT ON COLUMN `gen_team_member`.`status` IS '1=在册 0=停用';

CREATE TABLE IF NOT EXISTS `gen_license` (
  id bigint NOT NULL,
  license_key varchar(64) NOT NULL,
  plan varchar(20) NOT NULL DEFAULT 'ENTERPRISE',
  holder varchar(128) NOT NULL DEFAULT '',
  seats_total int NOT NULL DEFAULT 5,
  seats_used int NOT NULL DEFAULT 0,
  issued_at date DEFAULT NULL,
  expires_at date DEFAULT NULL,
  status varchar(16) NOT NULL DEFAULT 'ACTIVE',
  features varchar(500) NOT NULL DEFAULT '',
  create_by bigint DEFAULT NULL,
  create_time datetime DEFAULT CURRENT_TIMESTAMP,
  update_by bigint DEFAULT NULL,
  update_time datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  CONSTRAINT `uk_license_key` UNIQUE (license_key)
);

COMMENT ON TABLE `gen_license` IS '工作台企业授权';

COMMENT ON COLUMN `gen_license`.`id` IS '雪花ID';

COMMENT ON COLUMN `gen_license`.`license_key` IS '授权密钥';

COMMENT ON COLUMN `gen_license`.`plan` IS 'ENTERPRISE/TRIAL';

COMMENT ON COLUMN `gen_license`.`holder` IS '授权主体';

COMMENT ON COLUMN `gen_license`.`seats_total` IS '席位数';

COMMENT ON COLUMN `gen_license`.`seats_used` IS '已用席位';

COMMENT ON COLUMN `gen_license`.`issued_at` IS '签发日';

COMMENT ON COLUMN `gen_license`.`expires_at` IS '到期日';

COMMENT ON COLUMN `gen_license`.`status` IS 'ACTIVE/EXPIRED/REVOKED';

COMMENT ON COLUMN `gen_license`.`features` IS '授权功能清单，逗号分隔';
