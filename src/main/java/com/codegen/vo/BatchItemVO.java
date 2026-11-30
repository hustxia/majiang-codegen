package com.codegen.vo;

import lombok.Data;

/** 批次明细行 */
@Data
public class BatchItemVO {
    private String id;
    private String batchNo;
    private Integer rowNo;
    private String bizId;
    private String operation;
    private String status;
    private String failReason;
    private String rawJson;
    private String resultId;
}
