package com.codegen.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** 交付链签名（V4.30 W13 / V9.30 F-05），字段同 V9.29 验收签名 */
@Data
public class ReleaseSignDTO {

    @NotBlank(message = "conclusion 不能为空")
    private String conclusion;

    @Size(max = 1000, message = "opinion 最长 1000")
    private String opinion;

    @Size(max = 64, message = "signBy 最长 64")
    private String signBy;
}
