package com.codegen.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/** 创建巡检任务（V4.30 M2.4） */
@Data
public class InspectTaskCreateDTO {

    @NotNull(message = "projectId 不能为空")
    private Long projectId;

    @NotBlank(message = "任务名不能为空")
    @Size(max = 128, message = "任务名最长 128")
    private String taskName;

    @NotBlank(message = "baseUrl 不能为空")
    @Size(max = 500, message = "baseUrl 最长 500")
    private String baseUrl;

    /** 页面清单：路径 + 名称，非空且 ≤200 */
    @NotEmpty(message = "页面清单不能为空")
    private List<InspectPageItemDTO> pages;

    /** 视觉阈值 0~1，默认 0.15 */
    @DecimalMin(value = "0", message = "阈值不能小于 0")
    @DecimalMax(value = "1", message = "阈值不能大于 1")
    private BigDecimal threshold = new BigDecimal("0.1500");

    /** 登录态（可选）：生成工程若需登录才巡检 */
    private String token;
    private String cookie;

    /** 页面清单条目 */
    @Data
    public static class InspectPageItemDTO {
        @NotBlank(message = "pagePath 不能为空")
        private String pagePath;
        private String pageName;
    }
}
