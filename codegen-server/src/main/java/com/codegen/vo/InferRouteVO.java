package com.codegen.vo;

import lombok.Data;

/** V10.8 路由决策结果 VO */
@Data
public class InferRouteVO {

    private String taskType;
    private String sensitivity;
    private String decision;
    private String model;
    private String reason;
    private Boolean offline;
    private Boolean fallback;
    private Boolean success;
    private Long logId;
}
