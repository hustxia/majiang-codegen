-- H2 MODE=MySQL 版本（demo 模式用），由 convert_sql_to_h2.py 自动生成
-- 原始脚本: docs/sql/V9.32__memory.sql
-- 转换记录:

CREATE TABLE IF NOT EXISTS `gen_memory_item` (
  id bigint NOT NULL,
  project_id bigint NOT NULL,
  layer varchar(16) NOT NULL DEFAULT 'FACT',
  kind varchar(32) NOT NULL DEFAULT 'MANUAL',
  title varchar(200) NOT NULL DEFAULT '',
  content_md varchar(4000) NOT NULL DEFAULT '',
  tags varchar(500) NOT NULL DEFAULT '',
  source_type varchar(32) NOT NULL DEFAULT '',
  source_id bigint NOT NULL DEFAULT 0,
  slice_key varchar(128) NOT NULL DEFAULT '',
  weight decimal(4,3) NOT NULL DEFAULT 1.000,
  status varchar(16) NOT NULL DEFAULT 'ENABLED',
  expire_time datetime DEFAULT NULL,
  hit_count int NOT NULL DEFAULT 0,
  last_hit_time datetime DEFAULT NULL,
  create_by bigint DEFAULT NULL,
  create_time datetime DEFAULT CURRENT_TIMESTAMP,
  update_by bigint DEFAULT NULL,
  update_time datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  CONSTRAINT `uk_mem_source` UNIQUE (project_id, source_type, source_id, slice_key, deleted)
);

CREATE INDEX IF NOT EXISTS `idx_mem_proj_layer` ON `gen_memory_item` (project_id, layer, status, deleted);

COMMENT ON TABLE `gen_memory_item` IS '跨会话生成记忆条目';

COMMENT ON COLUMN `gen_memory_item`.`id` IS '雪花ID';

COMMENT ON COLUMN `gen_memory_item`.`project_id` IS '所属项目';

COMMENT ON COLUMN `gen_memory_item`.`layer` IS 'WORKING/FACT/EPISODE';

COMMENT ON COLUMN `gen_memory_item`.`kind` IS 'CONSTITUTION_SLICE/GATE_ISSUE/INSPECT_SIGN/RELEASE_SIGN/MANUAL';

COMMENT ON COLUMN `gen_memory_item`.`title` IS '记忆标题';

COMMENT ON COLUMN `gen_memory_item`.`content_md` IS '记忆正文(Markdown)';

COMMENT ON COLUMN `gen_memory_item`.`tags` IS '逗号分隔标签';

COMMENT ON COLUMN `gen_memory_item`.`source_type` IS '源类型/空=手工';

COMMENT ON COLUMN `gen_memory_item`.`source_id` IS '源记录ID/0=手工';

COMMENT ON COLUMN `gen_memory_item`.`slice_key` IS '切片键(段落标题)';

COMMENT ON COLUMN `gen_memory_item`.`weight` IS '基础权重';

COMMENT ON COLUMN `gen_memory_item`.`status` IS 'ENABLED/DISABLED';

COMMENT ON COLUMN `gen_memory_item`.`expire_time` IS 'WORKING 层过期时间';

COMMENT ON COLUMN `gen_memory_item`.`hit_count` IS '被召回次数';

COMMENT ON COLUMN `gen_memory_item`.`last_hit_time` IS '最近召回时间';

CREATE TABLE IF NOT EXISTS `gen_memory_recall_log` (
  id bigint NOT NULL,
  project_id bigint NOT NULL,
  query_text varchar(500) NOT NULL DEFAULT '',
  layers varchar(64) NOT NULL DEFAULT '',
  top_k int NOT NULL DEFAULT 5,
  min_score decimal(4,3) NOT NULL DEFAULT 0.300,
  hit_count int NOT NULL DEFAULT 0,
  top_score decimal(6,4) NOT NULL DEFAULT 0.0000,
  cost_ms int NOT NULL DEFAULT 0,
  hit_ids varchar(500) NOT NULL DEFAULT '',
  create_by bigint DEFAULT NULL,
  create_time datetime DEFAULT CURRENT_TIMESTAMP,
  update_by bigint DEFAULT NULL,
  update_time datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (id)
);

CREATE INDEX IF NOT EXISTS `idx_memlog_proj` ON `gen_memory_recall_log` (project_id, create_time);

COMMENT ON TABLE `gen_memory_recall_log` IS '记忆召回日志';

COMMENT ON COLUMN `gen_memory_recall_log`.`id` IS '雪花ID';

COMMENT ON COLUMN `gen_memory_recall_log`.`project_id` IS '所属项目';

COMMENT ON COLUMN `gen_memory_recall_log`.`query_text` IS '召回查询';

COMMENT ON COLUMN `gen_memory_recall_log`.`layers` IS '限定层/空=全部';

COMMENT ON COLUMN `gen_memory_recall_log`.`hit_ids` IS '命中ID(逗号分隔)';
