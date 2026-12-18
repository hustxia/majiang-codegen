-- V10.6.1 记忆治理白名单种子：全局默认策略（project_id=0），5 类来源均为「允许」
-- 语义：白名单外/无策略行 = 默认拒绝（fail-closed）；项目级行（project_id>0）可覆盖全局
-- 幂等：固定 id + INSERT IGNORE

INSERT IGNORE INTO gen_memory_policy
 (id, project_id, source_type, allowed, scope_desc, reason, create_by, create_time, update_by, update_time, deleted)
VALUES
 (9060001, 0, 'CONSTITUTION',  1, 'gen_spec_artifact（已确认 CONSTITUTION 的 Markdown 切片）', '项目宪法是长期事实的唯一事实源', 1, '2026-12-17 16:00:00', 1, '2026-12-17 16:00:00', 0),
 (9060002, 0, 'GATE_REPORT',   1, 'gen_quality_report（FAIL 或 BLOCKER>0 的门禁报告）',  '门禁失败经验属于历史事件，供后续避开同类问题', 1, '2026-12-17 16:00:00', 1, '2026-12-17 16:00:00', 0),
 (9060003, 0, 'INSPECT_SIGN',  1, 'gen_inspect_signature（验收签名结论与意见）',          '验收签名是人工决策记录，可追溯', 1, '2026-12-17 16:00:00', 1, '2026-12-17 16:00:00', 0),
 (9060004, 0, 'RELEASE_CHAIN', 1, 'gen_release_chain（SIGNED/REJECTED 发布链结论）',        '发布结论属于历史事件，防止重复踩坑', 1, '2026-12-17 16:00:00', 1, '2026-12-17 16:00:00', 0),
 (9060005, 0, 'MANUAL',        1, '手工新增/编辑入口（POST /gen/memory）',                 '平台内手工录入，经过凭据扫描后允许', 1, '2026-12-17 16:00:00', 1, '2026-12-17 16:00:00', 0);
