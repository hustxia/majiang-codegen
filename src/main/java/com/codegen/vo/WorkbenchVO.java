package com.codegen.vo;

import com.codegen.entity.GenLicense;
import com.codegen.entity.GenReviewComment;
import com.codegen.entity.GenWorkbenchStage;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.util.List;

/** AI 生成工作台返回 VO（V9.35） */
public class WorkbenchVO {

    /** 运行详情：头 + 8 阶段 */
    @Data
    public static class RunDetailVO {
        @JsonSerialize(using = ToStringSerializer.class)
        private Long id;
        private String runNo;
        private String runName;
        @JsonSerialize(using = ToStringSerializer.class)
        private Long projectId;
        private Long pipelineId;
        private Long specId;
        private String tableIds;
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
        private List<GenWorkbenchStage> stages;
    }

    /** Dashboard 汇总 */
    @Data
    public static class DashboardVO {
        private Long runTotal;
        private Long runSuccess;
        private Long runRunning;
        private Long runWaiting;
        private Long runFailed;
        /** 人工卡点触发总数（护栏确认 + 门禁复核 + 签名） */
        private Long humanGateHits;
        /** 平均复用率 = Σ(manDayUsed) / Σ(baseline 15 人日) */
        private Double reuseRate;
        /** 基准人日（首个系统） */
        private Integer baselineManDay;
        private Long commentTotal;
        private Long commentOpen;
        private Long memberCount;
        private GenLicense license;
        /** 最近 5 次运行摘要 */
        private List<RunBriefVO> recentRuns;
    }

    /** 运行简要 */
    @Data
    public static class RunBriefVO {
        @JsonSerialize(using = ToStringSerializer.class)
        private Long id;
        private String runNo;
        private String runName;
        private String status;
        private String currentStage;
        private Integer manDayUsed;
        private String lastMsg;
    }

    /** 回发 Agent 结果 */
    @Data
    public static class SendBackVO {
        private String reply;
        private Integer taskCount;
        private String status;
    }
}
