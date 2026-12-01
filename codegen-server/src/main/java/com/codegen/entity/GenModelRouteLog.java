package com.codegen.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.codegen.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/** 模型路由决策日志（V7.30 M3.2 / V9.34） */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gen_model_route_log")
public class GenModelRouteLog extends BaseEntity {

    private Long projectId;
    private String taskType;
    private String selectedProvider;
    private String providerType;
    private String candidates;
    private String fallbackFrom;
    private Integer promptTokens;
    private Integer completionTokens;
    private Integer tokenEstimated;
    private BigDecimal cost;
    /** 1=数据出内网（CLOUD）；敏感项目恒为 0 */
    private Integer outbound;
    private Integer success;
    private Integer latencyMs;
    private Integer budgetExceeded;
    private Integer overridden;
}
