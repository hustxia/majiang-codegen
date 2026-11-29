-- H2 MODE=MySQL 版本（demo 模式用），由 convert_sql_to_h2.py 自动生成
-- 原始脚本: docs/sql/V9.22__industry_paradigm_install.sql
-- 转换记录:

CREATE TABLE IF NOT EXISTS `gen_industry_paradigm` (
  id bigint NOT NULL,
  pack_key varchar(64) NOT NULL,
  industry varchar(64) NOT NULL,
  category varchar(64) NOT NULL DEFAULT '',
  version varchar(20) NOT NULL DEFAULT '1.0',
  hit_rate int NOT NULL DEFAULT 0,
  direct_tables int NOT NULL DEFAULT 0,
  external_systems int NOT NULL DEFAULT 0,
  dedup_note varchar(512) NOT NULL DEFAULT '',
  boundary_note varchar(512) NOT NULL DEFAULT '',
  core_chain varchar(512) NOT NULL DEFAULT '',
  sort_no int NOT NULL DEFAULT 0,
  enabled tinyint NOT NULL DEFAULT 1,
  create_time datetime DEFAULT CURRENT_TIMESTAMP,
  update_time datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  create_by bigint DEFAULT NULL,
  update_by bigint DEFAULT NULL,
  deleted tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  CONSTRAINT `uk_paradigm_key` UNIQUE (pack_key)
);

COMMENT ON COLUMN `gen_industry_paradigm`.`id` IS '雪花ID';

COMMENT ON COLUMN `gen_industry_paradigm`.`pack_key` IS '模板包key(对应industry-templates/*.json)';

COMMENT ON COLUMN `gen_industry_paradigm`.`industry` IS '行业:村务治理/城市管理/智慧园区/智慧种植';

COMMENT ON COLUMN `gen_industry_paradigm`.`category` IS '分类(与registry一致)';

COMMENT ON COLUMN `gen_industry_paradigm`.`version` IS '范式版本';

COMMENT ON COLUMN `gen_industry_paradigm`.`hit_rate` IS '生成器命中度(0-100)';

COMMENT ON COLUMN `gen_industry_paradigm`.`direct_tables` IS '直建表数';

COMMENT ON COLUMN `gen_industry_paradigm`.`external_systems` IS '必须外接的系统数';

COMMENT ON COLUMN `gen_industry_paradigm`.`dedup_note` IS '去重说明(哪些清单项合并)';

COMMENT ON COLUMN `gen_industry_paradigm`.`boundary_note` IS '不承诺边界';

COMMENT ON COLUMN `gen_industry_paradigm`.`core_chain` IS '业务主线(发现→立案→…)';

COMMENT ON COLUMN `gen_industry_paradigm`.`sort_no` IS '展示排序';

COMMENT ON COLUMN `gen_industry_paradigm`.`enabled` IS '0禁用 1启用';

CREATE TABLE IF NOT EXISTS `gen_industry_install` (
  id bigint NOT NULL,
  project_id bigint NOT NULL,
  pack_key varchar(64) NOT NULL,
  pack_version varchar(20) NOT NULL DEFAULT '',
  scope varchar(20) NOT NULL DEFAULT 'new',
  module_names text,
  table_count int NOT NULL DEFAULT 0,
  plan_summary text,
  status varchar(20) NOT NULL DEFAULT 'INSTALLED',
  install_time datetime DEFAULT CURRENT_TIMESTAMP,
  create_time datetime DEFAULT CURRENT_TIMESTAMP,
  update_time datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  create_by bigint DEFAULT NULL,
  update_by bigint DEFAULT NULL,
  deleted tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (id)
);

CREATE INDEX IF NOT EXISTS `idx_install_project` ON `gen_industry_install` (project_id, status);

COMMENT ON COLUMN `gen_industry_install`.`id` IS '雪花ID';

COMMENT ON COLUMN `gen_industry_install`.`project_id` IS '项目ID(sys_project.id)';

COMMENT ON COLUMN `gen_industry_install`.`pack_key` IS '范式包key';

COMMENT ON COLUMN `gen_industry_install`.`pack_version` IS '安装时的范式版本';

COMMENT ON COLUMN `gen_industry_install`.`scope` IS 'new新建系统/supplement补表';

COMMENT ON COLUMN `gen_industry_install`.`module_names` IS '安装的模块名JSON数组';

COMMENT ON COLUMN `gen_industry_install`.`table_count` IS 'plan表数';

COMMENT ON COLUMN `gen_industry_install`.`plan_summary` IS 'plan摘要JSON(模块数/表数/排除数/来源)';

COMMENT ON COLUMN `gen_industry_install`.`status` IS 'INSTALLED/REMOVED';
