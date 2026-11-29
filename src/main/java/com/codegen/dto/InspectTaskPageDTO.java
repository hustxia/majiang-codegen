package com.codegen.dto;

import lombok.Data;

/** 巡检任务分页查询（V4.30 M2.4） */
@Data
public class InspectTaskPageDTO {
    private Integer pageNum = 1;
    private Integer pageSize = 10;
    private Long projectId;
    /** PENDING/RUNNING/SUCCESS/FAILED，空=全部 */
    private String status;
    /** 任务名关键词 */
    private String keyword;
}
