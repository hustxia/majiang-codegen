package com.codegen.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/** 设为视觉基线（V4.30 M2.4） */
@Data
public class InspectBaselineDTO {
    @NotNull(message = "pageId 不能为空")
    private Long pageId;
    /** 基线归属项目（从页面对应任务反查，可由前端传入做校验） */
    private Long projectId;
}
