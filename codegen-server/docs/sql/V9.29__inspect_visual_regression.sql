-- V4.30 M2.4 截图验收与视觉回归：任务 / 页面结果 / 截图基线 / 验收签名
-- 幂等设计：全部 CREATE TABLE IF NOT EXISTS，可重复执行
-- 复用：不依赖新表外键到 gen_polish_*，只通过 project_id 逻辑关联项目

CREATE TABLE IF NOT EXISTS gen_inspect_task (
  id            bigint       NOT NULL COMMENT '雪花ID',
  project_id    bigint       NOT NULL COMMENT '所属项目',
  task_name     varchar(128) NOT NULL DEFAULT '' COMMENT '任务名称',
  base_url      varchar(500) NOT NULL DEFAULT '' COMMENT '被巡检工程baseUrl',
  page_limit    int          NOT NULL DEFAULT 200 COMMENT '页面上限(硬顶200)',
  threshold     decimal(5,4) NOT NULL DEFAULT 0.1500 COMMENT '视觉差异阈值(严格大于判崩坏)',
  status        varchar(16)  NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/RUNNING/SUCCESS/FAILED',
  page_total    int          NOT NULL DEFAULT 0 COMMENT '应巡检页数',
  page_pass     int          NOT NULL DEFAULT 0 COMMENT '通过页数',
  page_fail     int          NOT NULL DEFAULT 0 COMMENT '失败页数',
  console_err   int          NOT NULL DEFAULT 0 COMMENT 'console错误总数',
  page_err      int          NOT NULL DEFAULT 0 COMMENT 'pageerror总数',
  http_err      int          NOT NULL DEFAULT 0 COMMENT 'http失败总数',
  empty_table   int          NOT NULL DEFAULT 0 COMMENT '空表格异常页数',
  visual_break  int          NOT NULL DEFAULT 0 COMMENT '视觉崩坏页数',
  error_msg     varchar(1000) NOT NULL DEFAULT '' COMMENT '任务级失败原因',
  conclusion    varchar(16)  NOT NULL DEFAULT '' COMMENT 'PASS/REJECT/空=未签名',
  opinion       varchar(1000) NOT NULL DEFAULT '' COMMENT '验收备注',
  sign_by       varchar(64)  NOT NULL DEFAULT '' COMMENT '签名人',
  sign_time     datetime     DEFAULT NULL COMMENT '签名时间',
  create_by     bigint       DEFAULT NULL,
  create_time   datetime     DEFAULT CURRENT_TIMESTAMP,
  update_by     bigint       DEFAULT NULL,
  update_time   datetime     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted       tinyint      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_inspect_task_proj (project_id, create_time),
  KEY idx_inspect_task_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='截图验收巡检任务';

CREATE TABLE IF NOT EXISTS gen_inspect_page (
  id            bigint       NOT NULL COMMENT '雪花ID',
  task_id       bigint       NOT NULL COMMENT 'gen_inspect_task.id',
  page_path     varchar(500) NOT NULL DEFAULT '' COMMENT '页面路径(如 /order/list)',
  page_name     varchar(128) NOT NULL DEFAULT '' COMMENT '页面名称',
  title         varchar(128) NOT NULL DEFAULT '' COMMENT '实际打开title(404证据)',
  status        varchar(24)  NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/PASS/FAIL/ERROR/BASELINE_MISSING',
  console_err   int          NOT NULL DEFAULT 0 COMMENT 'consoleErrors条数',
  page_err      int          NOT NULL DEFAULT 0 COMMENT 'pageErrors条数',
  http_err      int          NOT NULL DEFAULT 0 COMMENT 'httpErrors条数',
  failed_req    int          NOT NULL DEFAULT 0 COMMENT 'failedRequests条数',
  empty_table   tinyint      NOT NULL DEFAULT 0 COMMENT '空表格异常(表格0行且分页N>0)',
  visual_diff   decimal(5,4) NOT NULL DEFAULT 0 COMMENT '视觉差异率0~1',
  visual_break  tinyint      NOT NULL DEFAULT 0 COMMENT '视觉崩坏(差异率>阈值)',
  screenshot    varchar(500) NOT NULL DEFAULT '' COMMENT '本次截图相对路径',
  console_detail varchar(2000) NOT NULL DEFAULT '' COMMENT '错误原文摘要(截断2000)',
  duration_ms   int          NOT NULL DEFAULT 0 COMMENT '页面耗时毫秒',
  create_by     bigint       DEFAULT NULL,
  update_by     bigint       DEFAULT NULL,
  create_time   datetime     DEFAULT CURRENT_TIMESTAMP,
  update_time   datetime     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted       tinyint      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_inspect_page (task_id, page_path, deleted),
  KEY idx_inspect_page_task (task_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='巡检页面结果';

CREATE TABLE IF NOT EXISTS gen_inspect_baseline (
  id            bigint       NOT NULL COMMENT '雪花ID',
  project_id    bigint       NOT NULL COMMENT '所属项目',
  page_path     varchar(500) NOT NULL DEFAULT '' COMMENT '页面路径(同项目唯一)',
  screenshot    varchar(500) NOT NULL DEFAULT '' COMMENT '基线截图相对路径',
  image_hash    varchar(64)  NOT NULL DEFAULT '' COMMENT '截图内容hash(快速相等判断)',
  set_by        varchar(64)  NOT NULL DEFAULT '' COMMENT '设为基线的人',
  set_time      datetime     DEFAULT CURRENT_TIMESTAMP,
  create_by     bigint       DEFAULT NULL,
  create_time   datetime     DEFAULT CURRENT_TIMESTAMP,
  update_by     bigint       DEFAULT NULL,
  update_time   datetime     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted       tinyint      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_inspect_baseline (project_id, page_path, deleted),
  KEY idx_inspect_baseline_proj (project_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='视觉回归基线截图';

CREATE TABLE IF NOT EXISTS gen_inspect_signature (
  id            bigint       NOT NULL COMMENT '雪花ID',
  task_id       bigint       NOT NULL COMMENT 'gen_inspect_task.id',
  conclusion    varchar(16)  NOT NULL COMMENT 'PASS/REJECT',
  opinion       varchar(1000) NOT NULL DEFAULT '' COMMENT '验收备注',
  sign_by       varchar(64)  NOT NULL DEFAULT '' COMMENT '签名人',
  sign_time     datetime     NOT NULL COMMENT '签名时间',
  create_by     bigint       DEFAULT NULL,
  create_time   datetime     DEFAULT CURRENT_TIMESTAMP,
  update_by     bigint       DEFAULT NULL,
  update_time   datetime     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted       tinyint      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_inspect_sign_task (task_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='验收签名留痕';
