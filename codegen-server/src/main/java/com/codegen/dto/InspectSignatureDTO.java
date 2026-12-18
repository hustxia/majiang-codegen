package com.codegen.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/** 验收签名（V4.30 M2.4） */
@Data
public class InspectSignatureDTO {
    @NotNull(message = "taskId 不能为空")
    private Long taskId;
    /** PASS / REJECT */
    @NotBlank(message = "结论不能为空")
    private String conclusion;
    private String opinion;
    private String signBy;
}
