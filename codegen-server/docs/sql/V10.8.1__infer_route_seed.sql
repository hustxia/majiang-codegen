-- V10.8 路由策略种子，雪花 ID 9201xxx
INSERT INTO gen_infer_route_policy (id, task_type, sensitivity, preferred_tier, reason, enabled)
VALUES
(9201001, 'SENSITIVE', 'SENSITIVE', 'LOCAL', '敏感代码/凭据类任务强制本地，绝不上云', 1),
(9201002, 'MODELING',  'NORMAL',   'LOCAL', '建模高频低成本调用走本地 qwen2.5-coder:7b', 1),
(9201003, 'GENERATE',  'NORMAL',   'LOCAL', '常规代码生成走本地，降本且离线可用', 1),
(9201004, 'VERIFY',    'NORMAL',   'LOCAL', '校验/门禁高频调用走本地', 1),
(9201005, 'CHAT',      'NORMAL',   'CLOUD', '复杂推理/开放问答走云端强模型', 1)
ON DUPLICATE KEY UPDATE sensitivity=VALUES(sensitivity), preferred_tier=VALUES(preferred_tier), reason=VALUES(reason), enabled=VALUES(enabled);
