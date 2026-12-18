package com.codegen.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/** 巡检卡点（V4.30 W13 / V9.30 F-04）：绑定既有任务或新建任务二选一 */
@Data
public class ReleaseInspectDTO {

    /** 绑定既有巡检任务 id（与 task 二选一） */
    private Long taskId;

    /** 新建巡检任务参数（与 taskId 二选一），结构同 V9.29 InspectTaskCreateDTO */
    private TaskSpec task;

    /** 是否 dryRun（透传 InspectRunDTO） */
    private Boolean dryRun = false;

    /** 新建任务参数载体 */
    @Data
    public static class TaskSpec {
        @NotNull(message = "projectId 不能为空")
        private Long projectId;
        @NotBlank(message = "taskName 不能为空")
        private String taskName;
        @NotBlank(message = "baseUrl 不能为空")
        private String baseUrl;
        private BigDecimal threshold;
        private String token;
        private String cookie;
        private List<PageItem> pages;
    }

    @Data
    public static class PageItem {
        @NotBlank(message = "pagePath 不能为空")
        private String pagePath;
        private String pageName;
    }
}
