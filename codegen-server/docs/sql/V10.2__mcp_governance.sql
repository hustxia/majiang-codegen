-- V10.2 MCP 权限治理：工具策略表 + 高危确认台账表
-- 迭代既有 MCP（GenMcpController / gen_mcp_call_log），不改写审计表。
-- 对齐 BaseEntity：雪花ID(bigint) + 审计列(bigint) + deleted 逻辑删除。
DROP TABLE IF EXISTS `gen_mcp_tool_policy`;
DROP TABLE IF EXISTS `gen_mcp_confirm`;

CREATE TABLE `gen_mcp_tool_policy` (
  `id`                bigint       NOT NULL COMMENT '雪花ID',
  `tool_name`         varchar(80)  NOT NULL COMMENT 'MCP 工具名，与 GenMcpServiceImpl.TOOLS 对齐',
  `display_name`      varchar(120) DEFAULT '' COMMENT '工具中文名',
  `risk_level`        varchar(16)  NOT NULL DEFAULT 'READ' COMMENT '分级：READ / WRITE / DANGEROUS',
  `whitelist_enabled` tinyint      NOT NULL DEFAULT 1 COMMENT '是否在白名单内：1 是 0 否',
  `need_confirm`      tinyint      NOT NULL DEFAULT 0 COMMENT '是否需要人工确认：1 是 0 否',
  `danger_types`      varchar(200) DEFAULT '' COMMENT '高危类型逗号分隔：DB_CREATE/DEPLOY/NETWORK/DATA_EXPORT',
  `remark`            varchar(300) DEFAULT '',
  `create_time`       datetime     DEFAULT CURRENT_TIMESTAMP,
  `update_time`       datetime     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `create_by`         bigint       DEFAULT NULL,
  `update_by`         bigint       DEFAULT NULL,
  `deleted`           tinyint      NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tool_name` (`tool_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='V10.2 MCP 工具安全策略（分级/白名单/确认）';

CREATE TABLE `gen_mcp_confirm` (
  `id`             bigint       NOT NULL COMMENT '雪花ID',
  `tool_name`      varchar(80)  NOT NULL COMMENT '请求确认的工具名',
  `risk_level`     varchar(16)  DEFAULT NULL,
  `danger_type`    varchar(40)  DEFAULT '' COMMENT '命中的高危类型',
  `arguments_json` text         COMMENT '调用入参 JSON 快照',
  `reason`         varchar(300) DEFAULT '',
  `status`         varchar(16)  NOT NULL DEFAULT 'REQUESTED' COMMENT 'REQUESTED / APPROVED / REJECTED',
  `requested_by`   varchar(64)  DEFAULT NULL COMMENT '发起确认的账号',
  `confirmed_by`   varchar(64)  DEFAULT NULL COMMENT '批准/驳回的账号',
  `confirm_time`   datetime     DEFAULT NULL,
  `create_time`    datetime     DEFAULT CURRENT_TIMESTAMP,
  `update_time`    datetime     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `create_by`      bigint       DEFAULT NULL,
  `update_by`      bigint       DEFAULT NULL,
  `deleted`        tinyint      NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  KEY `idx_confirm_status` (`status`),
  KEY `idx_confirm_tool` (`tool_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='V10.2 MCP 高危动作人工确认台账';
