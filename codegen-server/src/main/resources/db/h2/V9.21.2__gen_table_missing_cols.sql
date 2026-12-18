-- H2 MODE=MySQL 版本（demo 模式用），由 convert_sql_to_h2.py 自动生成
-- 原始脚本: docs/sql/V9.21.2__gen_table_missing_cols.sql
-- 转换记录:
-- [丢弃] information_schema 条件语句/诊断 SELECT
-- [条件DDL] ADD COLUMN IF NOT EXISTS gen_table pay_code
-- [丢弃] information_schema 条件语句/诊断 SELECT
-- [条件DDL] ADD COLUMN IF NOT EXISTS gen_table child_save_mode
-- [丢弃] information_schema 条件语句/诊断 SELECT
-- [条件DDL] ADD COLUMN IF NOT EXISTS gen_table print_title
-- [丢弃] information_schema 条件语句/诊断 SELECT
-- [条件DDL] ADD COLUMN IF NOT EXISTS gen_table print_landscape
-- [丢弃] information_schema 条件语句/诊断 SELECT
-- [条件DDL] ADD COLUMN IF NOT EXISTS gen_table print_barcode
-- [丢弃] information_schema 条件语句/诊断 SELECT
-- [条件DDL] ADD COLUMN IF NOT EXISTS gen_table print_qr
-- [丢弃] information_schema 条件语句/诊断 SELECT
-- [条件DDL] ADD COLUMN IF NOT EXISTS gen_converge_item create_by
-- [丢弃] information_schema 条件语句/诊断 SELECT
-- [条件DDL] ADD COLUMN IF NOT EXISTS gen_converge_item update_by

ALTER TABLE `gen_table` ADD COLUMN IF NOT EXISTS pay_code varchar(64) DEFAULT NULL;

COMMENT ON COLUMN `gen_table`.`pay_code` IS '表级支付绑定:非空=该表接入支付能力包';

ALTER TABLE `gen_table` ADD COLUMN IF NOT EXISTS child_save_mode tinyint NOT NULL DEFAULT 0;

COMMENT ON COLUMN `gen_table`.`child_save_mode` IS '子表保存模式:0=全量替换(默认) 1=按主键三路合并';

ALTER TABLE `gen_table` ADD COLUMN IF NOT EXISTS print_title varchar(100) DEFAULT NULL;

COMMENT ON COLUMN `gen_table`.`print_title` IS '打印页标题:NULL/空=回落表注释';

ALTER TABLE `gen_table` ADD COLUMN IF NOT EXISTS print_landscape tinyint DEFAULT NULL;

COMMENT ON COLUMN `gen_table`.`print_landscape` IS '横版打印:NULL/0=A4纵向 1=A4横向';

ALTER TABLE `gen_table` ADD COLUMN IF NOT EXISTS print_barcode varchar(64) DEFAULT NULL;

COMMENT ON COLUMN `gen_table`.`print_barcode` IS '打印条码字段名:NULL/空=不渲染';

ALTER TABLE `gen_table` ADD COLUMN IF NOT EXISTS print_qr varchar(64) DEFAULT NULL;

COMMENT ON COLUMN `gen_table`.`print_qr` IS '打印二维码字段名:NULL/空=不渲染';

ALTER TABLE `gen_converge_item` ADD COLUMN IF NOT EXISTS create_by bigint DEFAULT NULL;

COMMENT ON COLUMN `gen_converge_item`.`create_by` IS '创建人';

ALTER TABLE `gen_converge_item` ADD COLUMN IF NOT EXISTS update_by bigint DEFAULT NULL;

COMMENT ON COLUMN `gen_converge_item`.`update_by` IS '更新人';
