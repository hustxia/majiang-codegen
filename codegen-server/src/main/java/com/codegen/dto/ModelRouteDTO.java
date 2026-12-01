package com.codegen.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.math.BigDecimal;

/** 模型路由相关请求 DTO（V7.30 M3.2） */
public class ModelRouteDTO {

    @Data
    public static class ProviderDTO {
        @NotBlank(message = "providerCode 不能为空")
        private String providerCode;
        @NotBlank(message = "providerName 不能为空")
        private String providerName;
        @NotBlank(message = "providerType 不能为空")
        private String providerType;
        private String baseUrl;
        private String modelName;
        private String apiKey;
        private Integer timeoutSeconds;
        private BigDecimal priceInputPerK;
        private BigDecimal priceOutputPerK;
        private Integer priority;
        private Integer enabled;
    }

    @Data
    public static class PolicyDTO {
        private Long projectId;
        private String mode;
        private Integer sensitive;
        private String primaryProvider;
        private String fallbackProvider;
        private Long dailyTokenBudget;
        private Integer enabled;
    }

    @Data
    public static class PageDTO {
        private Integer pageNum = 1;
        private Integer pageSize = 20;
        private String keyword;
        private String providerType;
        private Long projectId;
        private String selectedProvider;
    }

    @Data
    public static class DecideDTO {
        private Long projectId;
        private String taskType;
        private Integer estimatedTokens;
    }
}
