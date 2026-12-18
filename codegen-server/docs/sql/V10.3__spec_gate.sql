-- V10.3 Spec-First 工作台：项目卡点配置表
-- 不改 gen_spec_artifact；仅配置每项目"必需工件类型"，放行判定读工件表。
-- 对齐 BaseEntity：雪花ID + 审计列 + deleted。
DROP TABLE IF EXISTS `gen_spec_gate`;

CREATE TABLE `gen_spec_gate` (
  `id`               bigint       NOT NULL COMMENT '雪花ID',
  `project_id`       bigint       NOT NULL COMMENT '项目ID',
  `required_types`   varchar(200) NOT NULL DEFAULT 'CONSTITUTION,SPEC,PLAN,TABLES,TASKS' COMMENT '必需工件类型逗号分隔',
  `gate_enabled`     tinyint      NOT NULL DEFAULT 1 COMMENT '是否启用卡点：1 启用 0 关闭',
  `remark`           varchar(300) DEFAULT '',
  `create_time`      datetime     DEFAULT CURRENT_TIMESTAMP,
  `update_time`      datetime     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `create_by`        bigint       DEFAULT NULL,
  `update_by`        bigint       DEFAULT NULL,
  `deleted`          tinyint      NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_gate_project` (`project_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='V10.3 Spec-First 工件卡点配置';
