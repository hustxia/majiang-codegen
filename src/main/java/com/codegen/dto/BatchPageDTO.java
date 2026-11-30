package com.codegen.dto;

import lombok.Data;

/** 批次台账 / 明细分页通用入参 */
@Data
public class BatchPageDTO {
    private Integer pageNum = 1;
    private Integer pageSize = 10;
    private String batchNo;
    private String bizType;
    /** 操作类型 CREATE/UPDATE/DELETE/IMPORT */
    private String operation;
    private String status;
}
