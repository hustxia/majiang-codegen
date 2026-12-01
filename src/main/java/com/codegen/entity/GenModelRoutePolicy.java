package com.codegen.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.codegen.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 项目模型路由策略（V7.30 M3.2 / V9.34） */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gen_model_route_policy")
public class GenModelRoutePolicy extends BaseEntity {

    public static final String MODE_AUTO = "AUTO";
    public static final String MODE_LOCAL_ONLY = "LOCAL_ONLY";
    public static final String MODE_CLOUD_ONLY = "CLOUD_ONLY";

    private Long projectId;
    private String mode;
    /**
     * DB 列 is_sensitive（sensitive 是 MySQL 8 保留字，坑库坑 74/80）。
     * 字段名与列名同名，避免 MyBatis-Plus 生成 `is_sensitive AS sensitive`——
     * 别名用保留字同样会 1064（2026-12-01 实测）。
     */
    private Integer isSensitive;
    private String primaryProvider;
    private String fallbackProvider;
    private Long dailyTokenBudget;
    private Integer enabled;
}
