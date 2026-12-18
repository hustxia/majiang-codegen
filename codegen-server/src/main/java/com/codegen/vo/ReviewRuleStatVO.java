package com.codegen.vo;

import lombok.Data;

import java.math.BigDecimal;

/** V10.4 规则置信度阈值 VO（合并规则目录与回填统计）。 */
@Data
public class ReviewRuleStatVO {

    private String ruleId;

    private String title;

    /** DET / LLM */
    private String engine;

    /** BLOCKER / WARN */
    private String severity;

    private Integer totalFeedback = 0;

    private Integer dismissCount = 0;

    private BigDecimal dismissRate = BigDecimal.ZERO;

    private BigDecimal confidenceThreshold = new BigDecimal("0.80");

    private Integer adjusted = 0;

    private String adjustReason = "";
}
