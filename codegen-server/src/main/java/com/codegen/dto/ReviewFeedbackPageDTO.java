package com.codegen.dto;

import lombok.Data;

/** V10.4 审查反馈台账分页查询条件。 */
@Data
public class ReviewFeedbackPageDTO {

    private Integer pageNum = 1;

    private Integer pageSize = 10;

    private String ruleId;

    /** CONFIRMED / FALSE_POSITIVE */
    private String verdict;
}
