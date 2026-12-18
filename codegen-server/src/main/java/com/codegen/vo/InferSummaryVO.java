package com.codegen.vo;

import lombok.Data;

/** V10.8 推理路由总览 */
@Data
public class InferSummaryVO {

    private Long decisionTotal = 0L;
    private Long localCount = 0L;
    private Long cloudCount = 0L;
    private Long fallbackCount = 0L;
    private Long offlineBlockedCount = 0L;
    private Long policyCount = 0L;
    /** 敏感任务本地率（%） */
    private Double sensitiveLocalRate = 0.0;
    /** 离线可用率：离线决策中成功执行的比例（%） */
    private Double offlineAvailableRate = 0.0;
}
