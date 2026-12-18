package com.codegen.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.util.List;

import com.codegen.dto.ReleaseInspectDTO;

/** 交付链详情（V4.30 W13 / V9.30）：链字段 + 三卡点摘要 */
@Data
public class ReleaseChainVO {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long projectId;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long pipelineId;

    private String chainName;
    private String tableIds;
    private String status;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long gateReportId;
    private String gateStatus;
    private Integer blockerCount;
    private String gateTime;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long inspectTaskId;
    private String inspectStatus;
    private String inspectTime;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long signatureId;
    private String signConclusion;
    private String signBy;
    private String signTime;

    private String lastMsg;
    private String createTime;

    /** 门禁卡点摘要（报告存在时非空；记录被删/未跑为 null） */
    private GateSummary gateReport;

    /** 巡检卡点摘要（任务存在时非空） */
    private InspectSummary inspectSummary;

    /** 签名留痕（存在时非空） */
    private SignatureSummary signature;

    /** 门禁报告摘要 */
    @Data
    public static class GateSummary {
        @JsonSerialize(using = ToStringSerializer.class)
        private Long reportId;
        private String status;
        private Boolean blocked;
        private Integer blockerCount;
        private Integer warnCount;
        private Integer issueCount;
        private Integer fileCount;
        private String engine;
        private String message;
        private Long elapsedMs;
    }

    /** 巡检任务摘要 */
    @Data
    public static class InspectSummary {
        @JsonSerialize(using = ToStringSerializer.class)
        private Long taskId;
        private String taskName;
        private String baseUrl;
        private String status;
        private Integer pageTotal;
        private Integer pagePass;
        private Integer pageFail;
        private Integer consoleErr;
        private Integer emptyTable;
        private Integer visualBreak;
        private String conclusion;
        private String signBy;
        private String signTime;
    }

    /** 签名留痕摘要 */
    @Data
    public static class SignatureSummary {
        @JsonSerialize(using = ToStringSerializer.class)
        private Long signatureId;
        @JsonSerialize(using = ToStringSerializer.class)
        private Long taskId;
        private String conclusion;
        private String opinion;
        private String signBy;
        private String signTime;
    }
}
