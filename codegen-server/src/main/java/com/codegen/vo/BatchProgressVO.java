package com.codegen.vo;

import lombok.Data;

/** 进度轮询响应 */
@Data
public class BatchProgressVO {
    private String batchNo;
    private String status;
    private Integer totalRows;
    private Integer okRows;
    private Integer failRows;
    private Integer totalShards;
    private Integer doneShards;
    private Integer failItemCount;
    private Boolean hasMore;
}
