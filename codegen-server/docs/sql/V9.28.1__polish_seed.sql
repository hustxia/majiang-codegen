-- V4.30 M2.3 种子数据：村务基线样本（4 候选 + 4 留痕 + 2 快照）
-- 幂等：先按业务键删除再插入
-- 外键列 id 取自 gen_table_column 真实种子（9103=test_suite.type / 9104=test_suite.enabled / 9201=test_env.id），保证 apply 可真实写回

DELETE FROM gen_polish_metric  WHERE project_id = 1;
DELETE FROM gen_polish_sync_log WHERE project_id = 1;
DELETE FROM gen_polish_candidate WHERE project_id = 1;

INSERT INTO gen_polish_candidate
  (id, project_id, column_id, table_name, column_name, target_kind, candidate, confidence, source, status, reason)
VALUES
  (2001, 1, 9103, 'test_suite', 'type',   'ENUM', 'cm_event_type',    0.9500, 'AUTO',   'APPLIED', '列名 _type 后缀 + 注释"事件类型" + 字典编码存在'),
  (2002, 1, 9104, 'test_suite', 'enabled','ENUM', 'cm_handle_status', 0.9200, 'AUTO',   'APPLIED', '列名 _status 后缀 + 注释"处置状态"'),
  (2003, 1, 9103, 'test_suite', 'type','ENUM', 'cm_patrol_result',0.6000, 'MANUAL', 'PENDING', '列名与注释冲突，人工指定待确认'),
  (2004, 1, 9201, 'test_env',  'id',      'REF',  'cm_grid',         0.8800, 'AUTO',   'APPLIED', '列名 _id 后缀 + 目标表 cm_grid 存在');

INSERT INTO gen_polish_sync_log
  (id, project_id, candidate_id, column_id, target_kind, target, dry_run, backend_ok, frontend_ok, dict_ok, result, error_msg)
VALUES
  (4001, 1, 2001, 9103, 'ENUM', 'cm_event_type',    0, 1, 1, 1, 'SUCCESS', ''),
  (4002, 1, 2002, 9104, 'ENUM', 'cm_handle_status', 0, 1, 1, 1, 'SUCCESS', ''),
  (4003, 1, 2004, 9201, 'REF',  'cm_grid',          0, 1, 1, 1, 'SUCCESS', ''),
  (4004, 1, 2003, 9103, 'ENUM', 'cm_patrol_result', 1, 0, 0, 0, 'SKIPPED', 'dryRun 预览，未写盘');

INSERT INTO gen_polish_metric
  (id, project_id, enum_total, enum_hit, ref_total, ref_hit, enum_rate, ref_rate, snapshot_time)
VALUES
  (5001, 1, 20, 17, 12, 10, 0.8500, 0.8333, '2026-11-29 10:00:00'),
  (5002, 1, 20, 18, 12, 10, 0.9000, 0.8333, '2026-11-29 15:00:00');
