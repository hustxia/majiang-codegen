-- ============================================================
-- V9.35 AI 生成工作台（V7.30 M3.3 第10期）
-- 幂等：CREATE TABLE IF NOT EXISTS
-- ============================================================

-- 编排运行头：一次"spec→护栏→生成→后处理→门禁→巡检→对账→签名"对应一行
CREATE TABLE IF NOT EXISTS gen_workbench_run (
  id                bigint       NOT NULL COMMENT '雪花ID',
  run_no            varchar(32)  NOT NULL DEFAULT '' COMMENT '运行号 WB+时间戳',
  run_name          varchar(128) NOT NULL DEFAULT '' COMMENT '运行名称',
  project_id        bigint       NOT NULL COMMENT 'sys_project.id',
  pipeline_id       bigint       DEFAULT NULL COMMENT 'gen_pipeline.id 可选关联',
  spec_id           bigint       DEFAULT NULL COMMENT 'gen_spec_artifact.id 可选关联',
  table_ids         varchar(1000) NOT NULL DEFAULT '' COMMENT '门禁扫描表ID清单，逗号分隔',
  inspect_json      varchar(2000) NOT NULL DEFAULT '' COMMENT '巡检参数JSON(baseUrl/pages/threshold等)',
  current_stage     varchar(20)  NOT NULL DEFAULT '' COMMENT '当前阶段 key',
  status            varchar(20)  NOT NULL DEFAULT 'INIT'
                    COMMENT 'INIT/RUNNING/WAIT_GUARD/WAIT_GATE/WAIT_SIGN/SUCCESS/FAILED/STOPPED',
  guardrail_status  varchar(16)  NOT NULL DEFAULT '' COMMENT '护栏卡点 PASS/CONFIRMED/空',
  guardrail_hits    int          NOT NULL DEFAULT 0 COMMENT '护栏命中数',
  gate_report_id    bigint       DEFAULT NULL COMMENT 'gen_quality_report.id',
  gate_blocker      int          NOT NULL DEFAULT 0 COMMENT '门禁 BLOCKER 数',
  gate_remark       varchar(500) NOT NULL DEFAULT '' COMMENT '人工放行备注',
  inspect_task_id   bigint       DEFAULT NULL COMMENT 'gen_inspect_task.id',
  inspect_status    varchar(16)  NOT NULL DEFAULT '' COMMENT '巡检卡点 PASS/FAIL/PENDING',
  converge_report_id bigint      DEFAULT NULL COMMENT 'gen_converge_report.id',
  converge_status   varchar(16)  NOT NULL DEFAULT '' COMMENT '对账 CONVERGED/CONFLICT/SKIPPED',
  signature_id      bigint       DEFAULT NULL COMMENT 'gen_inspect_signature.id',
  man_day_used      int          DEFAULT NULL COMMENT '本次交付人日（复用率计算，可空）',
  last_msg          varchar(500) NOT NULL DEFAULT '' COMMENT '最近一次阶段回显',
  create_by         bigint       DEFAULT NULL,
  create_time       datetime     DEFAULT CURRENT_TIMESTAMP,
  update_by         bigint       DEFAULT NULL,
  update_time       datetime     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted           tinyint      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_wb_project (project_id),
  KEY idx_wb_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI生成工作台编排运行头（M3.3）';

-- 编排阶段明细：一运行 8 步，step 顺序与 UI 屏12 一致
CREATE TABLE IF NOT EXISTS gen_workbench_stage (
  id           bigint       NOT NULL COMMENT '雪花ID',
  run_id       bigint       NOT NULL COMMENT 'gen_workbench_run.id',
  stage_key    varchar(20)  NOT NULL DEFAULT '' COMMENT 'SPEC/GUARDRAIL/GENERATE/POLISH/GATE/INSPECT/CONVERGE/SIGN',
  stage_name   varchar(64)  NOT NULL DEFAULT '' COMMENT '阶段中文名',
  stage_order  int          NOT NULL DEFAULT 1 COMMENT '顺序 1-8',
  is_human_gate tinyint     NOT NULL DEFAULT 0 COMMENT '人工卡点 1=是',
  status       varchar(16)  NOT NULL DEFAULT 'PENDING'
               COMMENT 'PENDING/RUNNING/WAIT_HUMAN/PASS/FAIL/SKIPPED',
  message      varchar(500) NOT NULL DEFAULT '' COMMENT '结果/原因摘要',
  ref_id       bigint       DEFAULT NULL COMMENT '引用产物id(报告/任务/签名)',
  ref_desc     varchar(200) NOT NULL DEFAULT '' COMMENT '引用产物描述',
  duration_ms  bigint       DEFAULT NULL COMMENT '耗时毫秒',
  started_at   datetime     DEFAULT NULL,
  finished_at  datetime     DEFAULT NULL,
  create_by    bigint       DEFAULT NULL,
  create_time  datetime     DEFAULT CURRENT_TIMESTAMP,
  update_by    bigint       DEFAULT NULL,
  update_time  datetime     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted      tinyint      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_wbs_run (run_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI生成工作台编排阶段明细';

-- 评审评论：行级引用 + @人 + 回发 Agent
CREATE TABLE IF NOT EXISTS gen_review_comment (
  id            bigint       NOT NULL COMMENT '雪花ID',
  run_id        bigint       NOT NULL COMMENT 'gen_workbench_run.id',
  module_name   varchar(64)  NOT NULL DEFAULT '' COMMENT '所属模块',
  author_name   varchar(64)  NOT NULL DEFAULT '' COMMENT '评论人',
  author_role   varchar(20)  NOT NULL DEFAULT 'REVIEWER' COMMENT 'OWNER/REVIEWER/DEV/AGENT',
  quote_file    varchar(200) NOT NULL DEFAULT '' COMMENT '行级引用文件',
  quote_snippet varchar(1000) NOT NULL DEFAULT '' COMMENT '引用代码片段',
  content       varchar(2000) NOT NULL DEFAULT '' COMMENT '评论内容',
  mentions      varchar(500) NOT NULL DEFAULT '' COMMENT '@的人，逗号分隔',
  status        varchar(16)  NOT NULL DEFAULT 'OPEN' COMMENT 'OPEN/SENT/RESOLVED',
  agent_reply   varchar(2000) NOT NULL DEFAULT '' COMMENT '回发 Agent 后的反馈摘要',
  sent_at       datetime     DEFAULT NULL COMMENT '回发时间',
  create_by     bigint       DEFAULT NULL,
  create_time   datetime     DEFAULT CURRENT_TIMESTAMP,
  update_by     bigint       DEFAULT NULL,
  update_time   datetime     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted       tinyint      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_rc_run (run_id),
  KEY idx_rc_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='团队协作评审评论';

-- 团队成员与角色
CREATE TABLE IF NOT EXISTS gen_team_member (
  id            bigint       NOT NULL COMMENT '雪花ID',
  member_name   varchar(64)  NOT NULL DEFAULT '' COMMENT '成员名',
  role_code     varchar(20)  NOT NULL DEFAULT 'DEV' COMMENT 'OWNER/REVIEWER/DEV',
  perm_summary  varchar(200) NOT NULL DEFAULT '' COMMENT '权限摘要',
  activity_desc varchar(200) NOT NULL DEFAULT '' COMMENT '本月活动描述',
  status        tinyint      NOT NULL DEFAULT 1 COMMENT '1=在册 0=停用',
  create_by     bigint       DEFAULT NULL,
  create_time   datetime     DEFAULT CURRENT_TIMESTAMP,
  update_by     bigint       DEFAULT NULL,
  update_time   datetime     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted       tinyint      NOT NULL DEFAULT 0,
  PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='工作台团队成员';

-- 企业授权 License
CREATE TABLE IF NOT EXISTS gen_license (
  id           bigint       NOT NULL COMMENT '雪花ID',
  license_key  varchar(64)  NOT NULL COMMENT '授权密钥',
  plan         varchar(20)  NOT NULL DEFAULT 'ENTERPRISE' COMMENT 'ENTERPRISE/TRIAL',
  holder       varchar(128) NOT NULL DEFAULT '' COMMENT '授权主体',
  seats_total  int          NOT NULL DEFAULT 5 COMMENT '席位数',
  seats_used   int          NOT NULL DEFAULT 0 COMMENT '已用席位',
  issued_at    date         DEFAULT NULL COMMENT '签发日',
  expires_at   date         DEFAULT NULL COMMENT '到期日',
  status       varchar(16)  NOT NULL DEFAULT 'ACTIVE' COMMENT 'ACTIVE/EXPIRED/REVOKED',
  features     varchar(500) NOT NULL DEFAULT '' COMMENT '授权功能清单，逗号分隔',
  create_by    bigint       DEFAULT NULL,
  create_time  datetime     DEFAULT CURRENT_TIMESTAMP,
  update_by    bigint       DEFAULT NULL,
  update_time  datetime     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted      tinyint      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_license_key (license_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='工作台企业授权';
