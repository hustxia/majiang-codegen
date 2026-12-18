package com.codegen.vo;

import lombok.Data;

/** V10.7 上下文工程总览 */
@Data
public class ContextSummaryVO {

    /** 评测记录数 */
    private Long evalCount = 0L;
    /** 平均 token 降幅 */
    private Double avgReductionPct = 0.0;
    /** 契约通过数 */
    private Long contractOkCount = 0L;
    /** 契约失败数 */
    private Long contractFailCount = 0L;
    /** 平均注入 token */
    private Double avgInjectedTokens = 0.0;
    /** 规范片段总数（启用） */
    private Long snippetTotal = 0L;
    /** 累计规范命中次数 */
    private Long specHitTotal = 0L;
}
