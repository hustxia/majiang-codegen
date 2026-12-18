package com.codegen.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/** V10.8 路由策略保存入参 */
@Data
public class InferPolicySaveDTO {

    private Long id;

    @NotBlank(message = "taskType 不能为空")
    private String taskType;

    private String sensitivity = "NORMAL";
    private String preferredTier = "AUTO";
    private String reason;
    private Integer enabled = 1;
}
