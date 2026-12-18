package com.codegen.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

/** 记忆新增/修改（V7.30 M3.1） */
@Data
public class MemoryItemDTO {
    @NotNull(message = "项目不能为空")
    private Long projectId;
    private String layer = "FACT";
    private String kind = "MANUAL";
    @NotBlank(message = "标题不能为空")
    private String title;
    @NotBlank(message = "正文不能为空")
    private String contentMd;
    private String tags;
    private BigDecimal weight = BigDecimal.ONE;
}
