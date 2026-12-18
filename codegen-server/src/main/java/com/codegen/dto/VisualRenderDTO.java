package com.codegen.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

/** V10.9 视觉交付渲染入参 */
@Data
public class VisualRenderDTO {

    private Long projectId = 0L;

    @NotBlank(message = "交付标题不能为空")
    private String title;

    @NotEmpty(message = "演示步骤不能为空")
    @Valid
    private List<StepDTO> steps;

    /** 比对基线交付ID；0 表示不比对（自身作为基线） */
    private Long baselineId = 0L;

    /** 帧摘要种子：默认 v10.9-baseline（与基线种子口径一致，同步骤可复现基线摘要） */
    private String seed = "v10.9-baseline";

    /** 差异阈值（%）：差异帧占比 ≤ 阈值视为通过，默认 0 */
    private Integer diffThreshold = 0;

    @Data
    public static class StepDTO {
        @NotBlank(message = "页面不能为空")
        private String page;
        private String description;
    }
}
