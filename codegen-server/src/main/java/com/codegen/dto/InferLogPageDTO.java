package com.codegen.dto;

import lombok.Data;

/** V10.8 决策日志分页入参 */
@Data
public class InferLogPageDTO {

    private Integer pageNum = 1;
    private Integer pageSize = 10;
    private String decision;
    private String taskType;
}
