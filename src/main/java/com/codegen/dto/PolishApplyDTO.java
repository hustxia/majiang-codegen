package com.codegen.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/** 后处理应用请求（V4.30 M2.3）；dryRun 默认 true */
@Data
public class PolishApplyDTO {
    @NotNull(message = "projectId 不能为空")
    private Long projectId;
    @NotEmpty(message = "candidateIds 不能为空")
    private List<Long> candidateIds;
    /** 默认 true：只预览不写盘 */
    private Boolean dryRun = true;
}
