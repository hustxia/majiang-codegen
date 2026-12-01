-- V9.37 工作台卡点 AI 辅助建议字段（MySQL，幂等）
ALTER TABLE gen_workbench_stage ADD COLUMN suggestion VARCHAR(500) DEFAULT NULL COMMENT 'AI 辅助建议（护栏/门禁/签名卡点）';
