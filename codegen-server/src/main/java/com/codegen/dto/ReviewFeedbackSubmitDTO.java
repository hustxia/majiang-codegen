package com.codegen.dto;

import lombok.Data;

/** V10.4 审查误报推翻反馈提交入参。 */
@Data
public class ReviewFeedbackSubmitDTO {

    /** gen_quality_issue.id */
    private Long issueId;

    /** CONFIRMED（问题有效）/ FALSE_POSITIVE（误报推翻） */
    private String verdict;

    /** 推翻/确认理由 */
    private String reason;

    private String reviewer;
}
