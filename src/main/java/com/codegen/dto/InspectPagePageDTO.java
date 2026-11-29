package com.codegen.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/** 巡检页面结果分页查询（V4.30 M2.4） */
@Data
public class InspectPagePageDTO {
    private Integer pageNum = 1;
    private Integer pageSize = 20;
    @NotNull(message = "taskId 不能为空")
    private Long taskId;
    /** PASS/FAIL/ERROR/BASELINE_MISSING，空=全部 */
    private String status;
}
