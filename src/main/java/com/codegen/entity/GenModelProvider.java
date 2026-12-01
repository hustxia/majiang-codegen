package com.codegen.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.codegen.common.entity.BaseEntity;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 模型提供方配置（V7.30 M3.2 / V9.34） */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gen_model_provider")
public class GenModelProvider extends BaseEntity {

    public static final String TYPE_LOCAL = "LOCAL";
    public static final String TYPE_CLOUD = "CLOUD";
    public static final String HEALTH_UNKNOWN = "UNKNOWN";
    public static final String HEALTHY = "HEALTHY";
    public static final String UNHEALTHY = "UNHEALTHY";

    private String providerCode;
    private String providerName;
    private String providerType;
    private String baseUrl;
    private String modelName;

    /** 密钥只写不回显：任何出口都置 null */
    @JsonIgnore
    @TableField("api_key")
    private String apiKey;

    private Integer timeoutSeconds;
    private BigDecimal priceInputPerK;
    private BigDecimal priceOutputPerK;
    private Integer priority;
    private String healthStatus;
    private LocalDateTime lastCheckTime;
    private Integer enabled;
}
