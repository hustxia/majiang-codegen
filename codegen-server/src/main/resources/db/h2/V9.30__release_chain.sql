-- H2 MODE=MySQL 版本（demo 模式用），由 convert_sql_to_h2.py 自动生成
-- 原始脚本: docs/sql/V9.30__release_chain.sql
-- 转换记录:

CREATE TABLE IF NOT EXISTS `gen_release_chain` (
  id bigint NOT NULL,
  project_id bigint NOT NULL,
  pipeline_id bigint DEFAULT NULL,
  chain_name varchar(128) NOT NULL DEFAULT '',
  table_ids varchar(1000) NOT NULL DEFAULT '',
  status varchar(20) NOT NULL DEFAULT 'INIT',
  gate_report_id bigint DEFAULT NULL,
  gate_status varchar(16) NOT NULL DEFAULT '',
  blocker_count int NOT NULL DEFAULT 0,
  inspect_task_id bigint DEFAULT NULL,
  inspect_status varchar(16) NOT NULL DEFAULT '',
  signature_id bigint DEFAULT NULL,
  sign_conclusion varchar(16) NOT NULL DEFAULT '',
  sign_by varchar(64) NOT NULL DEFAULT '',
  gate_time datetime DEFAULT NULL,
  inspect_time datetime DEFAULT NULL,
  sign_time datetime DEFAULT NULL,
  last_msg varchar(500) NOT NULL DEFAULT '',
  create_by bigint DEFAULT NULL,
  create_time datetime DEFAULT CURRENT_TIMESTAMP,
  update_by bigint DEFAULT NULL,
  update_time datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (id)
);

CREATE INDEX IF NOT EXISTS `idx_release_project` ON `gen_release_chain` (project_id);

CREATE INDEX IF NOT EXISTS `idx_release_status` ON `gen_release_chain` (status);

COMMENT ON TABLE `gen_release_chain` IS '集成发布交付链台账（W13 全链路联调）';

COMMENT ON COLUMN `gen_release_chain`.`id` IS '雪花ID';

COMMENT ON COLUMN `gen_release_chain`.`project_id` IS 'sys_project.id';

COMMENT ON COLUMN `gen_release_chain`.`pipeline_id` IS 'gen_pipeline.id，可选关联';

COMMENT ON COLUMN `gen_release_chain`.`chain_name` IS '链名称';

COMMENT ON COLUMN `gen_release_chain`.`table_ids` IS '门禁扫描表ID清单，逗号分隔';

COMMENT ON COLUMN `gen_release_chain`.`status` IS 'INIT/GATE_FAIL/GATE_PASS/INSPECT_PASS/SIGNED/REJECTED';

COMMENT ON COLUMN `gen_release_chain`.`gate_report_id` IS 'gen_quality_report.id';

COMMENT ON COLUMN `gen_release_chain`.`gate_status` IS '门禁卡点 PASS/FAIL';

COMMENT ON COLUMN `gen_release_chain`.`blocker_count` IS '门禁 BLOCKER 数';

COMMENT ON COLUMN `gen_release_chain`.`inspect_task_id` IS 'gen_inspect_task.id';

COMMENT ON COLUMN `gen_release_chain`.`inspect_status` IS '巡检卡点 PASS/FAIL/PENDING';

COMMENT ON COLUMN `gen_release_chain`.`signature_id` IS 'gen_inspect_signature.id';

COMMENT ON COLUMN `gen_release_chain`.`sign_conclusion` IS '签名结论 PASS/REJECT';

COMMENT ON COLUMN `gen_release_chain`.`sign_by` IS '签名人';

COMMENT ON COLUMN `gen_release_chain`.`gate_time` IS '门禁完成时间';

COMMENT ON COLUMN `gen_release_chain`.`inspect_time` IS '巡检完成时间';

COMMENT ON COLUMN `gen_release_chain`.`sign_time` IS '签名时间';

COMMENT ON COLUMN `gen_release_chain`.`last_msg` IS '最近一次卡点回显';
