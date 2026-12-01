-- V9.37 工作台卡点 AI 辅助建议字段（H2 + MySQL 兼容，幂等）
ALTER TABLE gen_workbench_stage ADD COLUMN suggestion VARCHAR(500) DEFAULT NULL;
