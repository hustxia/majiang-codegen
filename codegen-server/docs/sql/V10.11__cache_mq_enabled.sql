-- V10.11 Redis 缓存与 RocketMQ 消息能力包：sys_project 系统级开关
-- 三态可空（V4.4 教训）：NULL=未配置(关) 1=生成能力包 0=不生成
-- 回落唯一实现 GenTemplateModel.resolveCache / resolveMq，硬编码 0 兜底
-- 幂等：重复执行无副作用。执行顺序 V10.10 → 本脚本（AFTER chart_enabled）

SET @col_exists = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'sys_project'
      AND COLUMN_NAME = 'cache_enabled'
);
SET @ddl = IF(@col_exists = 0,
    'ALTER TABLE sys_project ADD COLUMN cache_enabled tinyint DEFAULT NULL COMMENT ''Redis缓存能力包:NULL=未配置(关) 1=生成 0=不生成'' AFTER chart_enabled',
    'SELECT ''column cache_enabled already exists'' AS info');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @col_exists = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'sys_project'
      AND COLUMN_NAME = 'mq_enabled'
);
SET @ddl = IF(@col_exists = 0,
    'ALTER TABLE sys_project ADD COLUMN mq_enabled tinyint DEFAULT NULL COMMENT ''RocketMQ消息能力包:NULL=未配置(关) 1=生成 0=不生成'' AFTER cache_enabled',
    'SELECT ''column mq_enabled already exists'' AS info');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SELECT COLUMN_NAME, COLUMN_TYPE, IS_NULLABLE, COLUMN_COMMENT
FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_project'
  AND COLUMN_NAME IN ('cache_enabled', 'mq_enabled');
