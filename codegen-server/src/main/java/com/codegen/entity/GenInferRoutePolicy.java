package com.codegen.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.codegen.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 云边推理路由策略（V10.8） */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gen_infer_route_policy")
public class GenInferRoutePolicy extends BaseEntity {

    public static final String SENS_SENSITIVE = "SENSITIVE";
    public static final String SENS_NORMAL = "NORMAL";
    public static final String TIER_LOCAL = "LOCAL";
    public static final String TIER_CLOUD = "CLOUD";
    public static final String TIER_AUTO = "AUTO";

    private String taskType;
    private String sensitivity;
    private String preferredTier;
    private String reason;
    private Integer enabled;
}
