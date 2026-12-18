package com.codegen.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/** V10.9 验签入参 */
@Data
public class VisualVerifyDTO {

    @NotNull(message = "交付ID不能为空")
    private Long deliveryId;
}
