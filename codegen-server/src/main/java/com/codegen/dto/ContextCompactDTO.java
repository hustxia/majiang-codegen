package com.codegen.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/** V10.7 上下文压缩入参 */
@Data
public class ContextCompactDTO {

    @NotBlank(message = "原始上下文不能为空")
    private String raw;

    private String scene = "GENERAL";

    /** 是否落一条评测记录（eval 接口用） */
    private Boolean save = false;

    /** 是否保留含变量的注释行（默认 true 保护契约） */
    private Boolean keepVarComment = true;
}
