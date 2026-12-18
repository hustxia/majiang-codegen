package com.codegen.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.codegen.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 云边推理路由决策日志（V10.8） */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gen_infer_route_log")
public class GenInferRouteLog extends BaseEntity {

    public static final String D_LOCAL = "LOCAL";
    public static final String D_CLOUD = "CLOUD";
    public static final String D_OFFLINE_BLOCKED = "OFFLINE_BLOCKED";
    public static final String D_FALLBACK_CLOUD = "FALLBACK_CLOUD";

    private String taskType;
    private String sensitivity;
    private String decision;
    private String model;
    private String reason;
    private Integer offline;
    private Integer localCapable;
    private Integer success;
    private Integer costMs;
}
