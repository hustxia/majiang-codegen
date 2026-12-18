-- V10.4 生成物审查左移：误报推翻反馈 + 规则置信度阈值统计
-- 依赖既有 M2.2 质量门禁表 gen_quality_report / gen_quality_issue（不改其结构）

CREATE TABLE IF NOT EXISTS `gen_review_feedback` (
  `id`          bigint       NOT NULL COMMENT '雪花ID',
  `issue_id`    bigint       NOT NULL COMMENT 'gen_quality_issue.id',
  `report_id`   bigint       NOT NULL DEFAULT '0' COMMENT 'gen_quality_report.id',
  `rule_id`     varchar(20)  NOT NULL DEFAULT '' COMMENT '规则ID(Q001..Q052)',
  `engine`      varchar(10)  NOT NULL DEFAULT 'DET' COMMENT '引擎: DET/LLM',
  `verdict`     varchar(20)  NOT NULL COMMENT '裁决: CONFIRMED(有效)/FALSE_POSITIVE(推翻)',
  `reason`      varchar(500) NOT NULL DEFAULT '' COMMENT '推翻/确认理由',
  `reviewer`    varchar(64)  NOT NULL DEFAULT 'admin' COMMENT '反馈人',
  `create_time` datetime     DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `create_by`   bigint       DEFAULT NULL,
  `update_by`   bigint       DEFAULT NULL,
  `deleted`     tinyint      NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_review_feedback_issue` (`issue_id`),
  KEY `idx_review_feedback_rule` (`rule_id`,`verdict`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='生成物审查误报推翻反馈 (V10.4)';

CREATE TABLE IF NOT EXISTS `gen_review_rule_stat` (
  `id`                   bigint       NOT NULL COMMENT '雪花ID',
  `rule_id`              varchar(20)  NOT NULL COMMENT '规则ID(Q001..Q052)',
  `rule_title`           varchar(200) NOT NULL DEFAULT '' COMMENT '规则标题',
  `engine`               varchar(10)  NOT NULL DEFAULT 'DET' COMMENT '引擎: DET/LLM',
  `severity`             varchar(20)  NOT NULL DEFAULT 'WARN' COMMENT '规则原级别: BLOCKER/WARN',
  `total_feedback`       int          NOT NULL DEFAULT '0' COMMENT '反馈总数',
  `dismiss_count`        int          NOT NULL DEFAULT '0' COMMENT '推翻数(FALSE_POSITIVE)',
  `dismiss_rate`         decimal(5,4) NOT NULL DEFAULT '0.0000' COMMENT '推翻率 = dismiss/total',
  `confidence_threshold` decimal(5,4) NOT NULL DEFAULT '0.8000' COMMENT '当前置信度阈值',
  `adjusted`             tinyint      NOT NULL DEFAULT '0' COMMENT '是否已按推翻率调整阈值',
  `adjust_reason`        varchar(500) NOT NULL DEFAULT '' COMMENT '最近一次阈值调整理由',
  `create_time`          datetime     DEFAULT CURRENT_TIMESTAMP,
  `update_time`          datetime     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `create_by`            bigint       DEFAULT NULL,
  `update_by`            bigint       DEFAULT NULL,
  `deleted`              tinyint      NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_review_rule_stat_rule` (`rule_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='生成物审查规则置信度阈值统计 (V10.4)';
