package com.codegen.vo;

import lombok.Data;

/** V10.9 验签结果 VO */
@Data
public class VisualVerifyVO {

    private Long deliveryId;
    private String manifestDigest;
    private String storedSignature;
    private String recomputedSignature;
    private Boolean verifyOk;
    private String message;
}
