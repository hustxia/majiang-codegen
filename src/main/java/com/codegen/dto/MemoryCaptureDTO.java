package com.codegen.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/** 自动捕获请求（V7.30 M3.1） */
@Data
public class MemoryCaptureDTO {
    @NotNull(message = "项目不能为空")
    private Long projectId;
}
