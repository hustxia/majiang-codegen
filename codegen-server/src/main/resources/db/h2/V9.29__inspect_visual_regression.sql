-- H2 MODE=MySQL 版本（demo 模式用），由 convert_sql_to_h2.py 自动生成
-- 原始脚本: docs/sql/V9.29__inspect_visual_regression.sql
-- 转换记录:

CREATE TABLE IF NOT EXISTS `gen_inspect_task` (
  id bigint NOT NULL,
  project_id bigint NOT NULL,
  task_name varchar(128) NOT NULL DEFAULT '',
  base_url varchar(500) NOT NULL DEFAULT '',
  page_limit int NOT NULL DEFAULT 200,
  threshold decimal(5,4) NOT NULL DEFAULT 0.1500,
  status varchar(16) NOT NULL DEFAULT 'PENDING',
  page_total int NOT NULL DEFAULT 0,
  page_pass int NOT NULL DEFAULT 0,
  page_fail int NOT NULL DEFAULT 0,
  console_err int NOT NULL DEFAULT 0,
  page_err int NOT NULL DEFAULT 0,
  http_err int NOT NULL DEFAULT 0,
  empty_table int NOT NULL DEFAULT 0,
  visual_break int NOT NULL DEFAULT 0,
  error_msg varchar(1000) NOT NULL DEFAULT '',
  conclusion varchar(16) NOT NULL DEFAULT '',
  opinion varchar(1000) NOT NULL DEFAULT '',
  sign_by varchar(64) NOT NULL DEFAULT '',
  sign_time datetime DEFAULT NULL,
  create_by bigint DEFAULT NULL,
  create_time datetime DEFAULT CURRENT_TIMESTAMP,
  update_by bigint DEFAULT NULL,
  update_time datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (id)
);

CREATE INDEX IF NOT EXISTS `idx_inspect_task_proj` ON `gen_inspect_task` (project_id, create_time);

CREATE INDEX IF NOT EXISTS `idx_inspect_task_status` ON `gen_inspect_task` (status);

COMMENT ON TABLE `gen_inspect_task` IS '截图验收巡检任务';

COMMENT ON COLUMN `gen_inspect_task`.`id` IS '雪花ID';

COMMENT ON COLUMN `gen_inspect_task`.`project_id` IS '所属项目';

COMMENT ON COLUMN `gen_inspect_task`.`task_name` IS '任务名称';

COMMENT ON COLUMN `gen_inspect_task`.`base_url` IS '被巡检工程baseUrl';

COMMENT ON COLUMN `gen_inspect_task`.`page_limit` IS '页面上限(硬顶200)';

COMMENT ON COLUMN `gen_inspect_task`.`threshold` IS '视觉差异阈值(严格大于判崩坏)';

COMMENT ON COLUMN `gen_inspect_task`.`status` IS 'PENDING/RUNNING/SUCCESS/FAILED';

COMMENT ON COLUMN `gen_inspect_task`.`page_total` IS '应巡检页数';

COMMENT ON COLUMN `gen_inspect_task`.`page_pass` IS '通过页数';

COMMENT ON COLUMN `gen_inspect_task`.`page_fail` IS '失败页数';

COMMENT ON COLUMN `gen_inspect_task`.`console_err` IS 'console错误总数';

COMMENT ON COLUMN `gen_inspect_task`.`page_err` IS 'pageerror总数';

COMMENT ON COLUMN `gen_inspect_task`.`http_err` IS 'http失败总数';

COMMENT ON COLUMN `gen_inspect_task`.`empty_table` IS '空表格异常页数';

COMMENT ON COLUMN `gen_inspect_task`.`visual_break` IS '视觉崩坏页数';

COMMENT ON COLUMN `gen_inspect_task`.`error_msg` IS '任务级失败原因';

COMMENT ON COLUMN `gen_inspect_task`.`conclusion` IS 'PASS/REJECT/空=未签名';

COMMENT ON COLUMN `gen_inspect_task`.`opinion` IS '验收备注';

COMMENT ON COLUMN `gen_inspect_task`.`sign_by` IS '签名人';

COMMENT ON COLUMN `gen_inspect_task`.`sign_time` IS '签名时间';

CREATE TABLE IF NOT EXISTS `gen_inspect_page` (
  id bigint NOT NULL,
  task_id bigint NOT NULL,
  page_path varchar(500) NOT NULL DEFAULT '',
  page_name varchar(128) NOT NULL DEFAULT '',
  title varchar(128) NOT NULL DEFAULT '',
  status varchar(24) NOT NULL DEFAULT 'PENDING',
  console_err int NOT NULL DEFAULT 0,
  page_err int NOT NULL DEFAULT 0,
  http_err int NOT NULL DEFAULT 0,
  failed_req int NOT NULL DEFAULT 0,
  empty_table tinyint NOT NULL DEFAULT 0,
  visual_diff decimal(5,4) NOT NULL DEFAULT 0,
  visual_break tinyint NOT NULL DEFAULT 0,
  screenshot varchar(500) NOT NULL DEFAULT '',
  console_detail varchar(2000) NOT NULL DEFAULT '',
  duration_ms int NOT NULL DEFAULT 0,
  create_by bigint DEFAULT NULL,
  update_by bigint DEFAULT NULL,
  create_time datetime DEFAULT CURRENT_TIMESTAMP,
  update_time datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  CONSTRAINT `uk_inspect_page` UNIQUE (task_id, page_path, deleted)
);

CREATE INDEX IF NOT EXISTS `idx_inspect_page_task` ON `gen_inspect_page` (task_id, status);

COMMENT ON TABLE `gen_inspect_page` IS '巡检页面结果';

COMMENT ON COLUMN `gen_inspect_page`.`id` IS '雪花ID';

COMMENT ON COLUMN `gen_inspect_page`.`task_id` IS 'gen_inspect_task.id';

COMMENT ON COLUMN `gen_inspect_page`.`page_path` IS '页面路径(如 /order/list)';

COMMENT ON COLUMN `gen_inspect_page`.`page_name` IS '页面名称';

COMMENT ON COLUMN `gen_inspect_page`.`title` IS '实际打开title(404证据)';

COMMENT ON COLUMN `gen_inspect_page`.`status` IS 'PENDING/PASS/FAIL/ERROR/BASELINE_MISSING';

COMMENT ON COLUMN `gen_inspect_page`.`console_err` IS 'consoleErrors条数';

COMMENT ON COLUMN `gen_inspect_page`.`page_err` IS 'pageErrors条数';

COMMENT ON COLUMN `gen_inspect_page`.`http_err` IS 'httpErrors条数';

COMMENT ON COLUMN `gen_inspect_page`.`failed_req` IS 'failedRequests条数';

COMMENT ON COLUMN `gen_inspect_page`.`empty_table` IS '空表格异常(表格0行且分页N>0)';

COMMENT ON COLUMN `gen_inspect_page`.`visual_diff` IS '视觉差异率0~1';

COMMENT ON COLUMN `gen_inspect_page`.`visual_break` IS '视觉崩坏(差异率>阈值)';

COMMENT ON COLUMN `gen_inspect_page`.`screenshot` IS '本次截图相对路径';

COMMENT ON COLUMN `gen_inspect_page`.`console_detail` IS '错误原文摘要(截断2000)';

COMMENT ON COLUMN `gen_inspect_page`.`duration_ms` IS '页面耗时毫秒';

CREATE TABLE IF NOT EXISTS `gen_inspect_baseline` (
  id bigint NOT NULL,
  project_id bigint NOT NULL,
  page_path varchar(500) NOT NULL DEFAULT '',
  screenshot varchar(500) NOT NULL DEFAULT '',
  image_hash varchar(64) NOT NULL DEFAULT '',
  set_by varchar(64) NOT NULL DEFAULT '',
  set_time datetime DEFAULT CURRENT_TIMESTAMP,
  create_by bigint DEFAULT NULL,
  create_time datetime DEFAULT CURRENT_TIMESTAMP,
  update_by bigint DEFAULT NULL,
  update_time datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  CONSTRAINT `uk_inspect_baseline` UNIQUE (project_id, page_path, deleted)
);

CREATE INDEX IF NOT EXISTS `idx_inspect_baseline_proj` ON `gen_inspect_baseline` (project_id);

COMMENT ON TABLE `gen_inspect_baseline` IS '视觉回归基线截图';

COMMENT ON COLUMN `gen_inspect_baseline`.`id` IS '雪花ID';

COMMENT ON COLUMN `gen_inspect_baseline`.`project_id` IS '所属项目';

COMMENT ON COLUMN `gen_inspect_baseline`.`page_path` IS '页面路径(同项目唯一)';

COMMENT ON COLUMN `gen_inspect_baseline`.`screenshot` IS '基线截图相对路径';

COMMENT ON COLUMN `gen_inspect_baseline`.`image_hash` IS '截图内容hash(快速相等判断)';

COMMENT ON COLUMN `gen_inspect_baseline`.`set_by` IS '设为基线的人';

CREATE TABLE IF NOT EXISTS `gen_inspect_signature` (
  id bigint NOT NULL,
  task_id bigint NOT NULL,
  conclusion varchar(16) NOT NULL,
  opinion varchar(1000) NOT NULL DEFAULT '',
  sign_by varchar(64) NOT NULL DEFAULT '',
  sign_time datetime NOT NULL,
  create_by bigint DEFAULT NULL,
  create_time datetime DEFAULT CURRENT_TIMESTAMP,
  update_by bigint DEFAULT NULL,
  update_time datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (id)
);

CREATE INDEX IF NOT EXISTS `idx_inspect_sign_task` ON `gen_inspect_signature` (task_id);

COMMENT ON TABLE `gen_inspect_signature` IS '验收签名留痕';

COMMENT ON COLUMN `gen_inspect_signature`.`id` IS '雪花ID';

COMMENT ON COLUMN `gen_inspect_signature`.`task_id` IS 'gen_inspect_task.id';

COMMENT ON COLUMN `gen_inspect_signature`.`conclusion` IS 'PASS/REJECT';

COMMENT ON COLUMN `gen_inspect_signature`.`opinion` IS '验收备注';

COMMENT ON COLUMN `gen_inspect_signature`.`sign_by` IS '签名人';

COMMENT ON COLUMN `gen_inspect_signature`.`sign_time` IS '签名时间';
