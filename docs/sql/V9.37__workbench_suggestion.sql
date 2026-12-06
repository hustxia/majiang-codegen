-- V9.37 工作台卡点 AI 辅助建议字段（MySQL，幂等）
-- 幂等：MySQL 8 不支持 ADD COLUMN IF NOT EXISTS，沿用 V9.21.2 的
--       information_schema + PREPARE 条件 DDL；重跑不会报 1060 Duplicate column。
SET @c := (SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'gen_workbench_stage' AND COLUMN_NAME = 'suggestion');
SET @s := IF(@c = 0,
    'ALTER TABLE gen_workbench_stage ADD COLUMN suggestion VARCHAR(500) DEFAULT NULL COMMENT ''AI 辅助建议（护栏/门禁/签名卡点）''',
    'SELECT 1');
PREPARE st FROM @s; EXECUTE st; DEALLOCATE PREPARE st;
