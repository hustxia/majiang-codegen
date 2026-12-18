-- V4.30 M2.4 种子数据：一个示例任务 + 四类页面样本(正常/console错误/空表格/视觉崩坏)
-- 依赖：V9.29__inspect_visual_regression.sql 先执行
-- 幂等：按固定 id + INSERT IGNORE，重复执行不新增重复行

-- 任务：村务系统验收巡检（已完成，未签名）
INSERT IGNORE INTO gen_inspect_task
 (id, project_id, task_name, base_url, page_limit, threshold, status, page_total, page_pass, page_fail,
  console_err, page_err, http_err, empty_table, visual_break, error_msg, conclusion, opinion, sign_by, sign_time,
  create_by, create_time, update_by, update_time, deleted)
VALUES
 (9301, 1, '村务系统-62页验收巡检', 'http://127.0.0.1:9040', 200, 0.1500, 'SUCCESS', 5, 1, 4,
  3, 1, 1, 1, 1, '', '', '', '', NULL,
  1, '2026-11-29 09:00:00', 1, '2026-11-29 09:05:00', 0);

-- 页面样本：1 正常 / 1 console错误 / 1 空表格 / 1 视觉崩坏 / 1 基线缺失
INSERT IGNORE INTO gen_inspect_page
 (id, task_id, page_path, page_name, title, status, console_err, page_err, http_err, failed_req,
  empty_table, visual_diff, visual_break, screenshot, console_detail, duration_ms, create_time, update_time, deleted)
VALUES
 (9311, 9301, '/demo/dashboard', '工作台', '村务管理后台', 'PASS', 0, 0, 0, 0,
  0, 0.0120, 0, 'inspect/9301/dashboard.png', '', 820, '2026-11-29 09:00:10', '2026-11-29 09:00:10', 0),
 (9312, 9301, '/demo/event', '事件中心', '事件中心-村务', 'FAIL', 2, 1, 0, 0,
  0, 0.0230, 0, 'inspect/9301/event.png', '[error] Uncaught TypeError: _vm.refText is not a function; [error] 请求失败', 1560, '2026-11-29 09:00:20', '2026-11-29 09:00:20', 0),
 (9313, 9301, '/demo/family', '人口台账', '人口台账-村务', 'FAIL', 0, 0, 0, 0,
  1, 0.0180, 0, 'inspect/9301/family.png', '空表格异常：表格0行但分页显示 共 128 条', 940, '2026-11-29 09:00:30', '2026-11-29 09:00:30', 0),
 (9314, 9301, '/demo/land', '土地台账', '土地台账-村务', 'FAIL', 0, 0, 0, 0,
  0, 0.4200, 1, 'inspect/9301/land.png', '视觉崩坏：差异率 0.4200 > 阈值 0.1500', 1120, '2026-11-29 09:00:40', '2026-11-29 09:00:40', 0),
 (9315, 9301, '/demo/report', '统计报表', '404 Not Found', 'ERROR', 0, 0, 1, 1,
  0, 0, 0, 'inspect/9301/report.png', 'httpErrors: [404] /demo/report；疑似路径被 Git Bash 转换', 310, '2026-11-29 09:00:50', '2026-11-29 09:00:50', 0);

-- 基线：3 页有基线，统计报表页无基线（演示 BASELINE_MISSING）
INSERT IGNORE INTO gen_inspect_baseline
 (id, project_id, page_path, screenshot, image_hash, set_by, set_time,
  create_by, create_time, update_by, update_time, deleted)
VALUES
 (9321, 1, '/demo/dashboard', 'inspect/baseline/dashboard.png', 'a1b2c3d4e5f60718293a4b5c6d7e8f90', 'admin', '2026-11-28 10:00:00',
  1, '2026-11-28 10:00:00', 1, '2026-11-28 10:00:00', 0),
 (9322, 1, '/demo/event', 'inspect/baseline/event.png', 'b2c3d4e5f60718293a4b5c6d7e8f90a1', 'admin', '2026-11-28 10:01:00',
  1, '2026-11-28 10:01:00', 1, '2026-11-28 10:01:00', 0),
 (9323, 1, '/demo/land', 'inspect/baseline/land.png', 'c3d4e5f60718293a4b5c6d7e8f90a1b2', 'admin', '2026-11-28 10:02:00',
  1, '2026-11-28 10:02:00', 1, '2026-11-28 10:02:00', 0);

-- 验收签名：示例为未签名（conclusion=''）；签名由看板操作产生，种子不预置 PASS 避免误导
-- 保留表结构示例说明：INSERT INTO gen_inspect_signature ... (task_id=9301, conclusion='REJECT', ...)
