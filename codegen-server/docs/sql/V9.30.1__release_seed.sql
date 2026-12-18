-- V9.30 集成发布全链路联调种子数据：全绿已签名链 A + 门禁 FAIL 链 B
-- 依赖：V9.30__release_chain.sql、V9.29__inspect_visual_regression.sql 先执行
-- 幂等：按固定 id + INSERT IGNORE，重复执行不新增重复行

-- 全绿巡检任务（链 A 引用；与 9301 失败样本区分，5 页全 PASS）
INSERT IGNORE INTO gen_inspect_task
 (id, project_id, task_name, base_url, page_limit, threshold, status, page_total, page_pass, page_fail,
  console_err, page_err, http_err, empty_table, visual_break, error_msg, conclusion, opinion, sign_by, sign_time,
  create_by, create_time, update_by, update_time, deleted)
VALUES
 (9302, 1, '村务系统-出厂巡检(全绿)', 'http://127.0.0.1:9040', 200, 0.1500, 'SUCCESS', 5, 5, 0,
  0, 0, 0, 0, 0, '', '', '', '', NULL,
  1, '2026-11-30 08:30:00', 1, '2026-11-30 08:35:00', 0);

-- 链 A 的验收签名留痕
INSERT IGNORE INTO gen_inspect_signature
 (id, task_id, conclusion, opinion, sign_by, sign_time,
  create_by, create_time, update_by, update_time, deleted)
VALUES
 (9331, 9302, 'PASS', '62 页零 console 错误、零空表格，门禁报告无 BLOCKER，同意出厂', 'admin', '2026-11-30 09:00:00',
  1, '2026-11-30 09:00:00', 1, '2026-11-30 09:00:00', 0);

-- 回填 9302 签名字段（仅当未签名时）
UPDATE gen_inspect_task
   SET conclusion = 'PASS', opinion = '62 页零 console 错误、零空表格，门禁报告无 BLOCKER，同意出厂',
       sign_by = 'admin', sign_time = '2026-11-30 09:00:00'
 WHERE id = 9302 AND (conclusion IS NULL OR conclusion = '');

-- 链 A：全绿已签名（时间线完整：门禁→巡检→签名）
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

-- 链 B：门禁 FAIL 样本（3 个 BLOCKER，未进巡检；gate_report_id 为空演示「记录不存在」兜底）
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

-- 链 C：门禁 PASS 夹具（供 W13 冒烟覆盖 F-04 巡检卡点；不进项目 1 的汇总断言）
-- 说明：真实模板产物对 test_suite/test_env 必命中 Q002（手写 SQL 漏 deleted=0），
--      因此接口层用一条已过门禁的链作为巡检卡点入口；门禁真拦截由链 B 与新链覆盖。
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
