-- H2 MODE=MySQL 版本（demo 模式用），对应 docs/sql/V10.11__cache_mq_enabled.sql
-- 幂等：ADD COLUMN IF NOT EXISTS，二遍执行无副作用

ALTER TABLE `sys_project` ADD COLUMN IF NOT EXISTS `cache_enabled` tinyint DEFAULT NULL;
ALTER TABLE `sys_project` ADD COLUMN IF NOT EXISTS `mq_enabled` tinyint DEFAULT NULL;

COMMENT ON COLUMN `sys_project`.`cache_enabled` IS 'Redis缓存能力包:NULL=未配置(关) 1=生成 0=不生成';
COMMENT ON COLUMN `sys_project`.`mq_enabled` IS 'RocketMQ消息能力包:NULL=未配置(关) 1=生成 0=不生成';
