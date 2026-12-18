package com.codegen.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.codegen.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 生成物审查误报推翻反馈（V10.4）；一个 issue 仅一条有效反馈（issue_id 唯一）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gen_review_feedback")
public class GenReviewFeedback extends BaseEntity {

    /** gen_quality_issue.id */
    private Long issueId;

    /** gen_quality_report.id */
    private Long reportId;

    /** 规则 ID Q001..Q052 */
    private String ruleId;

    /** DET / LLM */
    private String engine;

    /** CONFIRMED（有效）/ FALSE_POSITIVE（误报推翻） */
    private String verdict;

    private String reason;

    private String reviewer;
}
