-- V10.9 基线演示交付种子：雪花 ID 9301xxx（帧摘要为稳定态示例值，SHA-256 规范 64 位）
INSERT INTO gen_visual_delivery (id, project_id, title, step_count, manifest_digest, signature, baseline_id, diff_frames, diff_threshold, reproducible, verify_ok, verdict)
VALUES
(9301001, 1, '订单系统演示基线', 4,
 '6a22eb45fb4f1283befac5e88c301515ee27da78b7383d82b50f2ab95435c484',
 'SHA-256:6a22eb45fb4f1283befac5e88c301515ee27da78b7383d82b50f2ab95435c484',
 0, 0, 0, 1, 1, 'PASS')
ON DUPLICATE KEY UPDATE title=VALUES(title), manifest_digest=VALUES(manifest_digest), signature=VALUES(signature);

INSERT INTO gen_visual_frame (id, delivery_id, frame_no, page, description, frame_digest, baseline_digest, diff)
VALUES
(9301101, 9301001, 1, '/login', '登录页', '4505cb141569f83e561055a702e2c1bb068954aaf369241c07d2ab802368cc4f', '', 0),
(9301102, 9301001, 2, '/gen/table', '数据建模页', 'b47beba8fcde1a5ff642bbd045b6ba4163c12dc19abd7752a397c3f36d5aae65', '', 0),
(9301103, 9301001, 3, '/gen/pipeline', '流水线执行页', 'bb31b47ce9f6945369e91ca2da7202b5afeda56844ac10cfa7cd3e27558e22dd', '', 0),
(9301104, 9301001, 4, '/gen/output', '交付输出页', '6bc5bca96437ace33c638a8bdf1496fcce1341ac08646a925081dcb51620d3c8', '', 0)
ON DUPLICATE KEY UPDATE page=VALUES(page), description=VALUES(description), frame_digest=VALUES(frame_digest);
