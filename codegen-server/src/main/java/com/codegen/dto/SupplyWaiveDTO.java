package com.codegen.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/** V10.10 误报申诉入参 */
@Data
public class SupplyWaiveDTO {

    @NotBlank(message = "扫描ID不能为空")
    private String scanId;

    @NotBlank(message = "发现key不能为空")
    private String findingKey;

    @NotBlank(message = "申诉理由必填")
    private String reason;
}
