-- V9.37 工作台卡点 AI 辅助建议字段（H2，幂等）
-- MySQL 版见 docs/sql/V9.37__workbench_suggestion.sql（information_schema + PREPARE）；
-- H2 原生支持 ADD COLUMN IF NOT EXISTS，重跑不报 Column already exists。
ALTER TABLE gen_workbench_stage ADD COLUMN IF NOT EXISTS suggestion VARCHAR(500) DEFAULT NULL;
