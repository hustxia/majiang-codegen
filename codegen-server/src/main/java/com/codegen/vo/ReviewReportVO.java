package com.codegen.vo;

import lombok.Data;

import java.time.LocalDateTime;

/** V10.4 审查报告下拉项（近期质量门禁报告）。 */
@Data
public class ReviewReportVO {

    private Long id;

    private Long projectId;

    private String status;

    private Integer blockerCount = 0;

    private Integer warnCount = 0;

    private Integer issueCount = 0;

    private Integer fileCount = 0;

    private LocalDateTime createTime;
}
