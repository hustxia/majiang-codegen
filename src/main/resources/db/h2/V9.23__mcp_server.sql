-- H2 MODE=MySQL 版本（demo 模式用），由 convert_sql_to_h2.py 自动生成
-- 原始脚本: docs/sql/V9.23__mcp_server.sql
-- 转换记录:

CREATE TABLE IF NOT EXISTS `gen_mcp_call_log` (
  id bigint NOT NULL,
  tool_name varchar(64) NOT NULL,
  arguments_json mediumtext,
  status varchar(10) NOT NULL,
  result_summary varchar(2000) DEFAULT NULL,
  error_message varchar(2000) DEFAULT NULL,
  duration_ms bigint NOT NULL DEFAULT 0,
  create_time datetime DEFAULT CURRENT_TIMESTAMP,
  update_time datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  create_by bigint DEFAULT NULL,
  update_by bigint DEFAULT NULL,
  deleted tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (id)
);

CREATE INDEX IF NOT EXISTS `idx_mcp_log_time` ON `gen_mcp_call_log` (create_time);

CREATE INDEX IF NOT EXISTS `idx_mcp_log_tool` ON `gen_mcp_call_log` (tool_name, status);

COMMENT ON TABLE `gen_mcp_call_log` IS 'MCP工具调用审计日志';

COMMENT ON COLUMN `gen_mcp_call_log`.`id` IS '雪花ID';

COMMENT ON COLUMN `gen_mcp_call_log`.`tool_name` IS 'MCP工具名';

COMMENT ON COLUMN `gen_mcp_call_log`.`arguments_json` IS '调用参数JSON';

COMMENT ON COLUMN `gen_mcp_call_log`.`status` IS '调用状态:SUCCESS/FAILED';

COMMENT ON COLUMN `gen_mcp_call_log`.`result_summary` IS '成功结果摘要JSON(截断)';

COMMENT ON COLUMN `gen_mcp_call_log`.`error_message` IS '失败错误摘要(截断)';

COMMENT ON COLUMN `gen_mcp_call_log`.`duration_ms` IS '调用耗时毫秒';
