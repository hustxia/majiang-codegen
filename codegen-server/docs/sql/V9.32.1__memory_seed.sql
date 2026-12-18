-- V7.30 M3.1 跨会话生成记忆种子：项目1 三层记忆 + 一条召回日志
-- 依赖：V9.32__memory.sql 先执行；引用真实源记录（CONSTITUTION 9901011 / 门禁报告 / 发布链 9401）
-- 幂等：固定 id + INSERT IGNORE

INSERT IGNORE INTO gen_memory_item
 (id, project_id, layer, kind, title, content_md, tags, source_type, source_id, slice_key,
  weight, status, expire_time, hit_count, last_hit_time,
  create_by, create_time, update_by, update_time, deleted)
VALUES
 -- FACT：来自已确认 CONSTITUTION 9901011 的三条切片
 (9501, 1, 'FACT', 'CONSTITUTION_SLICE', '金额字段一律按分存储',
  '金额字段统一使用 bigint 按分存储，展示层除以 100。禁止用 double/float 表示金额，禁止在 SQL 里做浮点聚合。',
  '金额,bigint,分,规范', 'CONSTITUTION', 9901011, '金额规范',
  1.000, 'ENABLED', NULL, 3, '2026-11-30 10:00:00',
  1, '2026-11-29 09:00:00', 1, '2026-11-30 10:00:00', 0),
 (9502, 1, 'FACT', 'CONSTITUTION_SLICE', '枚举必须三处同步',
  '新增枚举时数据字典表、后端枚举类、前端字典 JSON 三处必须同步写盘；只改一处视为未完成，后处理引擎会检测命中度。',
  '枚举,字典,三处同步,后处理', 'CONSTITUTION', 9901011, '枚举规范',
  1.000, 'ENABLED', NULL, 1, NULL,
  1, '2026-11-29 09:00:00', 1, '2026-11-29 09:00:00', 0),
 (9503, 1, 'FACT', 'CONSTITUTION_SLICE', '菜单路径规则',
  '菜单路径为 /{系统编码}/{模块}/list；父菜单非空时不插编码段。命名规则唯一实现在 GenNaming，禁止手拼前缀。',
  '菜单,路径,命名,GenNaming', 'CONSTITUTION', 9901011, '菜单规范',
  1.000, 'ENABLED', NULL, 0, NULL,
  1, '2026-11-29 09:00:00', 1, '2026-11-29 09:00:00', 0),
 -- EPISODE：历史事件
 (9504, 1, 'EPISODE', 'GATE_ISSUE', '门禁拦截：手写 SQL 漏 deleted=0',
  'Q002 规则多次命中 TestEnvFullControllerTest 手写 SQL 未带 deleted=0，链转 GATE_FAIL。修复方式：所有查询补逻辑删条件，不要放宽门禁规则。',
  '门禁,Q002,deleted,坑', 'GATE_REPORT', 2127285695765590018, 'Q002',
  0.900, 'ENABLED', NULL, 2, '2026-11-30 11:00:00',
  1, '2026-11-30 08:50:00', 1, '2026-11-30 11:00:00', 0),
 (9505, 1, 'EPISODE', 'INSPECT_SIGN', '验收签名：村务系统全绿出厂',
  '巡检任务 9302 五页全 PASS、零 console 错误，验收签名结论 PASS，签名人 admin。可作为同项目后续交付的验收基线。',
  '巡检,签名,PASS,验收', 'INSPECT_SIGN', 9331, '',
  0.900, 'ENABLED', NULL, 0, NULL,
  1, '2026-11-30 09:00:00', 1, '2026-11-30 09:00:00', 0),
 (9506, 1, 'EPISODE', 'RELEASE_SIGN', '发布链 9401 已签名交付',
  '发布链 9401 走完门禁→巡检→签名，状态 SIGNED。同项目新链创建前需确认无未完结链，否则互斥拒绝。',
  '发布链,签名,互斥,SIGNED', 'RELEASE_CHAIN', 9401, '',
  0.900, 'ENABLED', NULL, 0, NULL,
  1, '2026-11-30 10:00:00', 1, '2026-11-30 10:00:00', 0),
 -- WORKING：短期上下文（一条已过期用于验证降权）
 (9507, 1, 'WORKING', 'MANUAL', '当前任务：V9.32 记忆模块',
  '本轮开发跨会话记忆，三层 WORKING/FACT/EPISODE，召回用本地 bigram TF 向量，不引外部依赖。',
  '当前任务,V9.32,记忆', 'MANUAL', 0, 'v932-task',
  0.600, 'ENABLED', '2026-12-01 14:30:00', 0, NULL,
  1, '2026-11-30 14:00:00', 1, '2026-11-30 14:00:00', 0),
 (9508, 1, 'WORKING', 'MANUAL', '已过期任务：V9.30 冒烟清理',
  'V9.30 冒烟遗留链需软删；巡检四表审计列曾漏建导致 500。任务已结束，召回时降权。',
  '过期任务,冒烟,审计列', 'MANUAL', 0, 'v930-cleanup',
  0.600, 'ENABLED', '2026-11-30 12:00:00', 0, NULL,
  1, '2026-11-30 08:00:00', 1, '2026-11-30 10:00:00', 0),
 -- 一条停用条目用于验证过滤
 (9509, 1, 'FACT', 'MANUAL', '停用条目：旧版金额方案',
  '旧版曾用 double 存金额，已废弃，勿采用。',
  '废弃,double,金额', 'MANUAL', 0, 'deprecated-money',
  1.000, 'DISABLED', NULL, 0, NULL,
  1, '2026-11-28 09:00:00', 1, '2026-11-29 09:00:00', 0);

INSERT IGNORE INTO gen_memory_recall_log
 (id, project_id, query_text, layers, top_k, min_score, hit_count, top_score, cost_ms, hit_ids,
  create_by, create_time, update_by, update_time, deleted)
VALUES
 (9601, 1, '金额字段怎么存', '', 5, 0.300, 2, 0.5123, 12, '9501,9504',
  1, '2026-11-30 10:00:00', 1, '2026-11-30 10:00:00', 0);
