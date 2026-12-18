package com.codegen.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/** V9.33 批量能力包配置：gen.batch.* */
@Data
@Component
@ConfigurationProperties(prefix = "gen.batch")
public class BatchProperties {

    /** 生成侧三态开关：OFF（默认，产物零 diff）/ MOCK（只预览）/ ON（写盘） */
    private String enabled = "OFF";
    /** 生成产物的包名 / 类名 / 模块名，供模板占位符替换 */
    private String packageName = "com.codegen.demo";
    private String className = "Demo";
    private String moduleName = "demo";
    private String tableComment = "示例";

    /** 分片大小 */
    private int shardSize = 500;
    /** 超过该行数才启用多线程，避免小批次的线程开销 */
    private int concurrencyThreshold = 500;
    /** 单批行数上限 */
    private int maxRows = 10000;

    private final Concurrency concurrency = new Concurrency();
    private final RateLimit rateLimit = new RateLimit();
    private final Retry retry = new Retry();

    @Data
    public static class Concurrency {
        private int corePoolSize = 4;
        private int maxPoolSize = 8;
        private int queueCapacity = 200;
        /** 全局信号量：最多同时跑几批 */
        private int maxParallelBatches = 8;
    }

    @Data
    public static class RateLimit {
        /** 每用户每分钟最多提交批次 */
        private int batchesPerMinute = 10;
    }

    @Data
    public static class Retry {
        private int maxAttempts = 3;
        private long backoffMs = 50;
    }
}
