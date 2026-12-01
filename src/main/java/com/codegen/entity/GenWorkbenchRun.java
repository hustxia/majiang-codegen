package com.codegen.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.codegen.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** AI 生成工作台编排运行头（V7.30 M3.3 / V9.35） */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gen_workbench_run")
public class GenWorkbenchRun extends BaseEntity {

    public static final String ST_INIT = "INIT";
    public static final String ST_RUNNING = "RUNNING";
    public static final String ST_WAIT_GUARD = "WAIT_GUARD";
    public static final String ST_WAIT_GATE = "WAIT_GATE";
    public static final String ST_WAIT_SIGN = "WAIT_SIGN";
    public static final String ST_SUCCESS = "SUCCESS";
    public static final String ST_FAILED = "FAILED";
    public static final String ST_STOPPED = "STOPPED";

    public static final String INSPECT_PASS = "PASS";
    public static final String INSPECT_FAIL = "FAIL";
    public static final String INSPECT_PENDING = "PENDING";

    public static final String CONVERGE_CONVERGED = "CONVERGED";
    public static final String CONVERGE_CONFLICT = "CONFLICT";
    public static final String CONVERGE_SKIPPED = "SKIPPED";

    /** 运行号 WB+时间戳 */
    private String runNo;
    private String runName;
    private Long projectId;
    private Long pipelineId;
    private Long specId;
    /** 门禁扫描表 ID 清单，逗号分隔 */
    private String tableIds;
    /** 巡检参数 JSON（baseUrl/pages/threshold 等） */
    private String inspectJson;
    private String currentStage;
    private String status;
    private String guardrailStatus;
    private Integer guardrailHits;
    private Long gateReportId;
    private Integer gateBlocker;
    private String gateRemark;
    private Long inspectTaskId;
    private String inspectStatus;
    private Long convergeReportId;
    private String convergeStatus;
    private Long signatureId;
    private Integer manDayUsed;
    private String lastMsg;
}
