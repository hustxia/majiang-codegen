package com.codegen.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.codegen.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * 生成物审查规则置信度阈值统计（V10.4）；每条规则一行，由误报推翻反馈回填驱动。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gen_review_rule_stat")
public class GenReviewRuleStat extends BaseEntity {

    private String ruleId;

    private String ruleTitle;

    /** DET / LLM */
    private String engine;

    /** 规则原级别 BLOCKER / WARN */
    private String severity;

    private Integer totalFeedback;

    private Integer dismissCount;

    private BigDecimal dismissRate;

    private BigDecimal confidenceThreshold;

    /** 0=基线 1=已按推翻率上调 */
    private Integer adjusted;

    private String adjustReason;
}
