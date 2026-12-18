package com.codegen.vo;

import lombok.Data;

import java.math.BigDecimal;

/** V10.4 生成物审查总览。 */
@Data
public class ReviewSummaryVO {

    private Long reportCount = 0L;

    private Long issueCount = 0L;

    private Long blockerCount = 0L;

    private Long warnCount = 0L;

    private Long detCount = 0L;

    private Long llmCount = 0L;

    private Long feedbackTotal = 0L;

    private Long dismissCount = 0L;

    private BigDecimal dismissRate = BigDecimal.ZERO;

    /** 已按推翻率上调置信度阈值的规则数 */
    private Long adjustedRuleCount = 0L;

    /** 规则全集数（QualityRuleCatalog.all()） */
    private Integer ruleCount = 0;
}
