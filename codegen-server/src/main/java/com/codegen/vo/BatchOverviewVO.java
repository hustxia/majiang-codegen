package com.codegen.vo;

import lombok.Data;

/** 看板汇总卡 */
@Data
public class BatchOverviewVO {
    private Long total;
    private Long success;
    private Long partial;
    private Long running;
    private Long failedRows;
}
