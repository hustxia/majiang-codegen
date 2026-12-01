package com.codegen.vo;

import lombok.Data;

import java.math.BigDecimal;

/** 模型路由相关响应 VO（V7.30 M3.2） */
public class ModelRouteVO {

    /** Provider 视图：apiKey 恒为 null（密钥不出后端） */
    @Data
    public static class ProviderVO {
        private String id;
        private String providerCode;
        private String providerName;
        private String providerType;
        private String baseUrl;
        private String modelName;
        /** 恒 null */
        private String apiKey;
        private Integer timeoutSeconds;
        private BigDecimal priceInputPerK;
        private BigDecimal priceOutputPerK;
        private Integer priority;
        private String healthStatus;
        private String lastCheckTime;
        private Integer enabled;
    }

    /** 路由决策结果 */
    @Data
    public static class DecisionVO {
        private String providerCode;
        private String providerName;
        private String providerType;
        private String baseUrl;
        private String modelName;
        private String apiKey;
        private String reasonChain;
        private Boolean sensitive;
        private Boolean outbound;
        private Boolean budgetExceeded;
        private Boolean overridden;
        private String fallbackFrom;
    }

    /** 健康检查结果 */
    @Data
    public static class HealthVO {
        private String providerCode;
        private String status;
        private Integer latencyMs;
        private String message;
    }

    /** 看板汇总 */
    @Data
    public static class DashboardVO {
        private BigDecimal monthCost = BigDecimal.ZERO;
        private Long callCount = 0L;
        private Integer localRatio = 0;
        private Long sensitiveCount = 0L;
        private Long successCount = 0L;
        private Long failCount = 0L;
    }
}
