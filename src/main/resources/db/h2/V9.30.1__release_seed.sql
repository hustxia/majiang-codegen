-- H2 MODE=MySQL 版本（demo 模式用），由 convert_sql_to_h2.py 自动生成
-- 原始脚本: docs/sql/V9.30.1__release_seed.sql
-- 转换记录:

INSERT IGNORE INTO gen_inspect_task
 (id, project_id, task_name, base_url, page_limit, threshold, status, page_total, page_pass, page_fail,
  console_err, page_err, http_err, empty_table, visual_break, error_msg, conclusion, opinion, sign_by, sign_time,
  create_by, create_time, update_by, update_time, deleted)
VALUES
 (9302, 1, '村务系统-出厂巡检(全绿)', 'http://127.0.0.1:9040', 200, 0.1500, 'SUCCESS', 5, 5, 0,
  0, 0, 0, 0, 0, '', '', '', '', NULL,
  1, '2026-11-30 08:30:00', 1, '2026-11-30 08:35:00', 0);

INSERT IGNORE INTO gen_inspect_signature
 (id, task_id, conclusion, opinion, sign_by, sign_time,
  create_by, create_time, update_by, update_time, deleted)
VALUES
 (9331, 9302, 'PASS', '62 页零 console 错误、零空表格，门禁报告无 BLOCKER，同意出厂', 'admin', '2026-11-30 09:00:00',
  1, '2026-11-30 09:00:00', 1, '2026-11-30 09:00:00', 0);

UPDATE gen_inspect_task
   SET conclusion = 'PASS', opinion = '62 页零 console 错误、零空表格，门禁报告无 BLOCKER，同意出厂',
       sign_by = 'admin', sign_time = '2026-11-30 09:00:00'
 WHERE id = 9302 AND (conclusion IS NULL OR conclusion = '');

INSERT IGNORE INTO gen_release_chain
 (id, project_id, pipeline_id, chain_name, table_ids, status,
  gate_report_id, gate_status, blocker_count, inspect_task_id, inspect_status,
  signature_id, sign_conclusion, sign_by, gate_time, inspect_time, sign_time, last_msg,
  create_by, create_time, update_by, update_time, deleted)
VALUES
 (9401, 1, NULL, '村务系统出厂联调', '101,102,103', 'SIGNED',
  NULL, 'PASS', 0, 9302, 'PASS',
  9331, 'PASS', 'admin', '2026-11-30 08:40:00', '2026-11-30 08:35:00', '2026-11-30 09:00:00', '签名完成：同意出厂',
  1, '2026-11-30 08:30:00', 1, '2026-11-30 09:00:00', 0);

INSERT IGNORE INTO gen_release_chain
 (id, project_id, pipeline_id, chain_name, table_ids, status,
  gate_report_id, gate_status, blocker_count, inspect_task_id, inspect_status,
  signature_id, sign_conclusion, sign_by, gate_time, inspect_time, sign_time, last_msg,
  create_by, create_time, update_by, update_time, deleted)
VALUES
 (9402, 1, NULL, '城管事件中心联调', '201,202', 'GATE_FAIL',
  NULL, 'FAIL', 3, NULL, '',
  NULL, '', '', '2026-11-30 08:50:00', NULL, NULL, '门禁拦截：命中 3 个 BLOCKER（SQL 注入/雪花 ID 精度/枚举缺失），修复后重跑门禁',
  1, '2026-11-30 08:45:00', 1, '2026-11-30 08:50:00', 0);

INSERT IGNORE INTO gen_release_chain
 (id, project_id, pipeline_id, chain_name, table_ids, status,
  gate_report_id, gate_status, blocker_count, inspect_task_id, inspect_status,
  signature_id, sign_conclusion, sign_by, gate_time, inspect_time, sign_time, last_msg,
  create_by, create_time, update_by, update_time, deleted)
VALUES
 (9403, 7301003, NULL, '巡检卡点夹具（门禁已过）', '9001,9002', 'GATE_PASS',
  NULL, 'PASS', 0, NULL, '',
  NULL, '', '', '2026-11-30 08:55:00', NULL, NULL, '门禁通过，等待巡检卡点（冒烟夹具）',
  1, '2026-11-30 08:52:00', 1, '2026-11-30 08:55:00', 0);
