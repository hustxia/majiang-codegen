package com.codegen.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/** 后处理手动纠正（V4.30 M2.3） */
@Data
public class PolishCorrectDTO {
    @NotNull(message = "id 不能为空")
    private Long id;
    @NotEmpty(message = "target 不能为空")
    private String target;
    private String reason;
}
