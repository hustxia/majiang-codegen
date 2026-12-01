-- ============================================================
-- V9.35.1 AI 生成工作台 种子数据（幂等：INSERT IGNORE，固定 id 9601+）
-- 挂项目 1；运行 9605 = 门禁卡点待复核演示链，运行 9606 = 全绿交付演示链
-- ============================================================

-- License（企业版，授权至 2027-06-30，席位 5）
INSERT IGNORE INTO gen_license
(id, license_key, plan, holder, seats_total, seats_used, issued_at, expires_at, status, features, create_by, create_time)
VALUES
(9601, 'CG-ENT-2026-DEMO-0001', 'ENTERPRISE', '码匠科技（演示授权）', 5, 3, '2026-12-01', '2027-06-30', 'ACTIVE',
 '编排工作台,团队协作,本地模型路由,跨会话记忆', 1, NOW());

-- 团队成员（对齐 UI 屏13）
INSERT IGNORE INTO gen_team_member (id, member_name, role_code, perm_summary, activity_desc, status, create_by, create_time) VALUES
(9602, '林工', 'OWNER',    '全部 + 验收签名',   '6 系统交付',          1, 1, NOW()),
(9603, '王工', 'REVIEWER', '评审 + 反馈回发',   '47 条评论',           1, 1, NOW()),
(9604, '张工', 'REVIEWER', '评审 + 规则维护',   '31 条评论 · 3 规则',  1, 1, NOW());

-- 运行 9605：进行到门禁人工卡点（WAIT_GATE）
INSERT IGNORE INTO gen_workbench_run
(id, run_no, run_name, project_id, spec_id, table_ids, inspect_json, current_stage, status,
 guardrail_status, guardrail_hits, gate_report_id, gate_blocker, gate_remark,
 inspect_task_id, inspect_status, converge_report_id, converge_status, signature_id, man_day_used, last_msg, create_by, create_time)
VALUES
(9605, 'WB20261201093001', '网格化事件处置 · 出厂编排', 1, NULL, '', '', 'GATE', 'WAIT_GATE',
 'CONFIRMED', 2, NULL, 2, '',
 NULL, '', NULL, '', NULL, 6,
 '门禁确定性扫描完成：2 阻断 3 警告，等待人工复核', 1, NOW());

-- 运行 9605 的 8 步阶段（对齐屏12 示例）
INSERT IGNORE INTO gen_workbench_stage
(id, run_id, stage_key, stage_name, stage_order, is_human_gate, status, message, ref_id, ref_desc, duration_ms, started_at, finished_at, create_by, create_time) VALUES
(9611, 9605, 'SPEC',      'Spec 工件链',   1, 0, 'PASS',      'spec v6 草案 · tasks 12 项 · 非目标 3 项', NULL, '', 2100,  NOW(), NOW(), 1, NOW()),
(9612, 9605, 'GUARDRAIL', '领域护栏',      2, 1, 'PASS',      '人工确认 · 拦截 2 次 · 冲突修正 1 次',      NULL, '', NULL,  NOW(), NOW(), 1, NOW()),
(9613, 9605, 'GENERATE',  '生成执行',      3, 0, 'SKIPPED',   '未关联流水线（对存量表跑质量链）',          NULL, '', NULL,  NULL, NULL, 1, NOW()),
(9614, 9605, 'POLISH',    '后处理',        4, 0, 'PASS',      '枚举命中 88% / 关联命中 79% · 三处同步一致', NULL, '', 46000, NOW(), NOW(), 1, NOW()),
(9615, 9605, 'GATE',      '质量门禁',      5, 1, 'WAIT_HUMAN','确定性扫描完成：2 阻断 3 警告，等待人工复核', NULL, '', NULL,  NOW(), NULL, 1, NOW()),
(9616, 9605, 'INSPECT',   '截图验收',      6, 0, 'PENDING',   '门禁复核通过后自动触发',                    NULL, '', NULL,  NULL, NULL, 1, NOW()),
(9617, 9605, 'CONVERGE',  'Converge 对账', 7, 0, 'PENDING',   '目标：Converged',                           NULL, '', NULL,  NULL, NULL, 1, NOW()),
(9618, 9605, 'SIGN',      '验收签名',      8, 1, 'PENDING',   '人工确认后交付',                            NULL, '', NULL,  NULL, NULL, 1, NOW());

-- 运行 9606：全绿交付演示链（SUCCESS，man_day 9，基准 15 → 复用率 60%）
INSERT IGNORE INTO gen_workbench_run
(id, run_no, run_name, project_id, spec_id, table_ids, inspect_json, current_stage, status,
 guardrail_status, guardrail_hits, gate_report_id, gate_blocker, gate_remark,
 inspect_task_id, inspect_status, converge_report_id, converge_status, signature_id, man_day_used, last_msg, create_by, create_time)
VALUES
(9606, 'WB20261128150001', '种植季核算 · 交付编排', 1, NULL, '', '', 'SIGN', 'SUCCESS',
 'CONFIRMED', 0, NULL, 0, '全绿放行',
 NULL, 'PASS', NULL, 'CONVERGED', NULL, 9,
 '签名交付完成 · 第二系统人日 9（首个 15）', 1, NOW());

INSERT IGNORE INTO gen_workbench_stage
(id, run_id, stage_key, stage_name, stage_order, is_human_gate, status, message, ref_id, ref_desc, duration_ms, started_at, finished_at, create_by, create_time) VALUES
(9621, 9606, 'SPEC',      'Spec 工件链',   1, 0, 'PASS', 'spec v4 CONFIRMED',                        NULL, '', 1800,  NOW(), NOW(), 1, NOW()),
(9622, 9606, 'GUARDRAIL', '领域护栏',      2, 1, 'PASS', '人工确认 · 零拦截',                        NULL, '', NULL,  NOW(), NOW(), 1, NOW()),
(9623, 9606, 'GENERATE',  '生成执行',      3, 0, 'PASS', '关联流水线成功 · 12 步全绿',                NULL, 'PPL20261123224609', 46000, NOW(), NOW(), 1, NOW()),
(9624, 9606, 'POLISH',    '后处理',        4, 0, 'PASS', '枚举命中 90% / 关联命中 82%',               NULL, '', 38000, NOW(), NOW(), 1, NOW()),
(9625, 9606, 'GATE',      '质量门禁',      5, 1, 'PASS', '人工复核放行 · 0 阻断',                     NULL, '', NULL,  NOW(), NOW(), 1, NOW()),
(9626, 9606, 'INSPECT',   '截图验收',      6, 0, 'PASS', '页面全 PASS · console 零错误',              NULL, '', 120000, NOW(), NOW(), 1, NOW()),
(9627, 9606, 'CONVERGE',  'Converge 对账', 7, 0, 'PASS', 'missing=0 extra=0 → Converged',            NULL, '', 5000,  NOW(), NOW(), 1, NOW()),
(9628, 9606, 'SIGN',      '验收签名',      8, 1, 'PASS', '签名交付完成（种子演示数据）',               NULL, '', NULL,  NOW(), NOW(), 1, NOW());

-- 评审评论（对齐屏13 评审流示例）
INSERT IGNORE INTO gen_review_comment
(id, run_id, module_name, author_name, author_role, quote_file, quote_snippet, content, mentions, status, agent_reply, sent_at, create_by, create_time)
VALUES
(9631, 9605, '事件派遣', '王工', 'REVIEWER', 'DispatchServiceImpl.java:45', 'if (urgent == 2) { ... }',
 '紧急程度判断用了魔法数字，建议引用 @张工 定的枚举。另外这块反馈请 Agent 按坑库 #08 重构。',
 '张工', 'OPEN', '', NULL, 1, NOW()),
(9632, 9605, '事件派遣', '张工', 'REVIEWER', '', '',
 '确认。补充：派遣超时提醒的时间阈值应放进 constitution.md，跨会话生效，别再硬编码了。',
 '', 'OPEN', '', NULL, 1, NOW()),
(9633, 9605, '事件派遣', '工作台Agent', 'AGENT', '', '',
 '已收到 2 项反馈：① 按 #08 重构魔法数字 → 枚举引用（预计 1 个任务）② 超时阈值写入 constitution.md 并注入后续生成。点击"回发 Agent 重跑"执行。',
 '', 'OPEN', '', NULL, 1, NOW());
