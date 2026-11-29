package com.codegen.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/** 后处理扫描请求（V4.30 M2.3） */
@Data
public class PolishScanDTO {
    @NotNull(message = "projectId 不能为空")
    private Long projectId;
}
