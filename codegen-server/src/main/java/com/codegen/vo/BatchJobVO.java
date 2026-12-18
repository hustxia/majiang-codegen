package com.codegen.vo;

import lombok.Data;

/** 批次台账行：ID 全部字符串化 */
@Data
public class BatchJobVO {
    private String id;
    private String batchNo;
    private String bizType;
    private String operation;
    private String mode;
    private String status;
    private Integer totalRows;
    private Integer okRows;
    private Integer failRows;
    private Integer totalShards;
    private Integer doneShards;
    private String requestBy;
    private String startTime;
    private String endTime;
    private String failSummary;
}
