-- V10.9 视觉交付流水线：交付记录 / 关键帧
-- 幂等：CREATE TABLE IF NOT EXISTS；雪花 ID；审计列齐全；deleted 逻辑删除；utf8mb4

CREATE TABLE IF NOT EXISTS gen_visual_delivery (
  id             bigint       NOT NULL COMMENT '雪花ID',
  project_id     bigint       NOT NULL DEFAULT 0 COMMENT '所属项目',
  title          varchar(200) NOT NULL COMMENT '交付标题',
  step_count     int          NOT NULL DEFAULT 0 COMMENT '步骤数(=关键帧数)',
  manifest_digest varchar(64) NOT NULL DEFAULT '' COMMENT '帧清单规范化摘要(SHA-256)',
  signature      varchar(128) NOT NULL DEFAULT '' COMMENT '回归签名(algo:SHA-256:digest)',
  baseline_id    bigint       NOT NULL DEFAULT 0 COMMENT '比对基线交付ID(0=自身为基线)',
  diff_frames    int          NOT NULL DEFAULT 0 COMMENT '与基线差异帧数',
  diff_threshold int          NOT NULL DEFAULT 0 COMMENT '差异阈值(%)',
  reproducible   tinyint      NOT NULL DEFAULT 1 COMMENT '可复现: 同输入两次摘要一致',
  verify_ok      tinyint      NOT NULL DEFAULT 1 COMMENT '验签通过',
  verdict        varchar(16)  NOT NULL DEFAULT 'PASS' COMMENT 'PASS/FAIL',
  cost_ms        int          NOT NULL DEFAULT 0,
  create_by      bigint       DEFAULT NULL,
  create_time    datetime     DEFAULT CURRENT_TIMESTAMP,
  update_by      bigint       DEFAULT NULL,
  update_time    datetime     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted        tinyint      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_visual_proj (project_id, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='视觉交付记录（V10.9）';

CREATE TABLE IF NOT EXISTS gen_visual_frame (
  id           bigint       NOT NULL COMMENT '雪花ID',
  delivery_id  bigint       NOT NULL COMMENT '所属交付',
  frame_no     int          NOT NULL COMMENT '帧序号(从1开始)',
  page         varchar(120) NOT NULL DEFAULT '' COMMENT '页面/路由',
  description  varchar(300) NOT NULL DEFAULT '' COMMENT '演示步骤描述',
  frame_digest varchar(64)  NOT NULL DEFAULT '' COMMENT '稳定态帧摘要(SHA-256)',
  baseline_digest varchar(64) NOT NULL DEFAULT '' COMMENT '基线对应帧摘要',
  diff         tinyint      NOT NULL DEFAULT 0 COMMENT '是否与基线不同: 1差异/0一致',
  create_by    bigint       DEFAULT NULL,
  create_time  datetime     DEFAULT CURRENT_TIMESTAMP,
  update_by    bigint       DEFAULT NULL,
  update_time  datetime     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted      tinyint      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_visualframe (delivery_id, frame_no, deleted),
  KEY idx_visualframe_did (delivery_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='视觉交付关键帧（V10.9）';
