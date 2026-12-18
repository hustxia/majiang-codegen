-- V10.1 Skills 分发层：技能包元数据表（全局，不绑项目）
CREATE TABLE IF NOT EXISTS `gen_skill_pack` (
  `id`          bigint       NOT NULL COMMENT '雪花ID',
  `code`        varchar(64)  NOT NULL COMMENT '技能包编码 (如 modeling/ddl-preview)',
  `name`        varchar(128) NOT NULL DEFAULT '' COMMENT '技能包名称',
  `category`    varchar(32)  NOT NULL DEFAULT 'general' COMMENT '分类: modeling/schema/gen/verify/rollback/general',
  `description` varchar(500) NOT NULL DEFAULT '' COMMENT '触发描述 (SKILL.md frontmatter.description)',
  `version`     varchar(32)  NOT NULL DEFAULT '1.0.0' COMMENT '技能包版本',
  `trigger_desc` varchar(500) NOT NULL DEFAULT '' COMMENT '路由触发说明',
  `status`      varchar(20)  NOT NULL DEFAULT 'ACTIVE' COMMENT '状态: ACTIVE/DISABLED',
  `source`      varchar(20)  NOT NULL DEFAULT 'classpath' COMMENT '来源: classpath/user',
  `file_path`   varchar(255) NOT NULL DEFAULT '' COMMENT 'SKILL.md 相对路径',
  `create_time` datetime     DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `create_by`   bigint       DEFAULT NULL,
  `update_by`   bigint       DEFAULT NULL,
  `deleted`     tinyint      NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_skill_code` (`code`),
  KEY `idx_skill_cat` (`category`,`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Agent 技能包元数据 (V10.1)';
