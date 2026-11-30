package com.codegen.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

/** 记忆召回请求（V7.30 M3.1） */
@Data
public class MemoryRecallDTO {
    @NotNull(message = "项目不能为空")
    private Long projectId;
    @NotBlank(message = "查询不能为空")
    private String query;
    /** 逗号分隔层过滤，空=全部 */
    private String layers;
    private Integer topK = 5;
    private BigDecimal minScore = new BigDecimal("0.300");
}
