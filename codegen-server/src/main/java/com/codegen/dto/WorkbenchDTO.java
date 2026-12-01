package com.codegen.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/** AI 生成工作台相关请求 DTO（V7.30 M3.3 / V9.35） */
public class WorkbenchDTO {

    @Data
    public static class RunCreateDTO {
        @NotBlank(message = "runName 不能为空")
        private String runName;
        @NotNull(message = "projectId 不能为空")
        private Long projectId;
        /** 可选关联流水线 */
        private Long pipelineId;
        /** 可选关联 SPEC 工件 */
        private Long specId;
        /** 门禁扫描表 ID 清单 */
        private List<Long> tableIds;
        /** 巡检参数 JSON（baseUrl/pages/threshold 等） */
        private String inspectJson;
        /** 本次交付人日（复用率计算，可空） */
        private Integer manDayUsed;
    }

    @Data
    public static class PageDTO {
        private Integer pageNum = 1;
        private Integer pageSize = 20;
        private Long projectId;
        private String status;
        private String keyword;
    }

    @Data
    public static class GateApproveDTO {
        /** APPROVE=放行 REJECT=驳回 */
        @NotBlank(message = "action 不能为空")
        private String action;
        private String remark;
    }

    @Data
    public static class SignDTO {
        @NotBlank(message = "signBy 不能为空")
        private String signBy;
        private String opinion;
        /** 本次交付人日 */
        private Integer manDayUsed;
    }

    @Data
    public static class CommentDTO {
        @NotNull(message = "runId 不能为空")
        private Long runId;
        @NotBlank(message = "content 不能为空")
        private String content;
        private String moduleName;
        private String authorName;
        private String authorRole;
        private String quoteFile;
        private String quoteSnippet;
        /** @ 的人，逗号分隔 */
        private String mentions;
    }

    @Data
    public static class CommentPageDTO {
        private Integer pageNum = 1;
        private Integer pageSize = 20;
        private Long runId;
        private String status;
        private String moduleName;
    }

    @Data
    public static class LicenseDTO {
        private String holder;
        private Integer seatsTotal;
        private String status;
        private String features;
    }
}
