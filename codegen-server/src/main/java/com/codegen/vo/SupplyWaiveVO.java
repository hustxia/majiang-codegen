package com.codegen.vo;

import lombok.Data;

/** V10.10 申诉回填结果 VO */
@Data
public class SupplyWaiveVO {

    private Long scanId;
    private String findingKey;
    private String reason;
    private String status;
    private String newVerdict;
    private String message;
}
