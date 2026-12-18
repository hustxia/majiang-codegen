package com.codegen.vo;

import lombok.Data;

/** 验收看板概览（V4.30 M2.4）：全项目任务/页面聚合，与明细统计同口径 */
@Data
public class InspectOverviewVO {
    private Long taskTotal;
    private Long pageTotal;
    private Long pagePass;
    private Long pageFail;
    private Long consoleErr;
    private Long emptyTable;
    private Long visualBreak;
    private String latestTime;
}
