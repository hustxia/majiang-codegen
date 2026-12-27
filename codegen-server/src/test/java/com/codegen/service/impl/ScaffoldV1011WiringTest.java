package com.codegen.service.impl;

import com.codegen.util.GenTemplateModel;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * V10.11 接线契约与 Writer 单测：钉死「双 OFF 零 diff / 开关 ON 能力包关键红线」。
 */
class ScaffoldV1011WiringTest {

    private static final String PKG = "com.demo";
    private static final String PROJECT = "demo-app";
    private static final String PREFIX = "demo-app";

    @Test
    @DisplayName("三态回落：NULL/0=关，1=开")
    void 三态回落() {
        assertFalse(GenTemplateModel.resolveCache(null));
        assertFalse(GenTemplateModel.resolveCache(0));
        assertTrue(GenTemplateModel.resolveCache(1));
        assertFalse(GenTemplateModel.resolveMq(null));
        assertFalse(GenTemplateModel.resolveMq(0));
        assertTrue(GenTemplateModel.resolveMq(1));
    }

    @Test
    @DisplayName("pom/yml/compose：双 OFF 逐字节零 diff")
    void 双关零diff() {
        String pom = "<project><dependencyManagement><dependencies></dependencies></dependencyManagement>"
                + "<dependencies></dependencies></project>";
        String yml = "spring:\n  application:\n    name: demo\n";
        String compose = "services:\n  mysql:\n    image: mysql:8.0\nvolumes:\n  mysql-data:\n";
        assertEquals(pom, ScaffoldMqWriter.withMqDependencies(
                ScaffoldCacheWriter.withCacheDependencies(pom, false), false));
        assertEquals(yml, ScaffoldMqWriter.withMqYml(
                ScaffoldCacheWriter.withCacheYml(yml, false, PROJECT), false, PROJECT));
        assertEquals(compose, ScaffoldMqWriter.withMiddlewareCompose(compose, false, false, PROJECT));
    }

    @Test
    @DisplayName("pom/yml：单开关 ON 时只注入对应侧依赖与配置")
    void 单开独立注入() {
        String pom = "<project><dependencies></dependencies></project>";
        String yml = "spring:\n  application:\n    name: demo\n";
        String cachePom = ScaffoldCacheWriter.withCacheDependencies(pom, true);
        assertTrue(cachePom.contains("spring-boot-starter-data-redis"));
        assertTrue(cachePom.contains("spring-boot-starter-cache"));
        assertFalse(cachePom.contains("rocketmq-spring-boot-starter"));
        assertTrue(cachePom.indexOf("spring-boot-starter-data-redis") > cachePom.indexOf("</dependencyManagement>"),
                "依赖必须注入顶层 <dependencies>，不能落进 dependencyManagement");
        String cacheYml = ScaffoldCacheWriter.withCacheYml(yml, true, PROJECT);
        assertTrue(cacheYml.contains("  data:\n    # V10.11 Redis 缓存：Boot 3.x 前缀为 spring.data.redis"),
                "Boot 3.x 必须使用 spring.data.redis 前缀");
        assertTrue(cacheYml.contains("    redis:\n      enabled: false"),
                "可选 Redis 默认不参与 /actuator/health 聚合（坑库 微服务拆分 9）");
        assertTrue(cacheYml.contains("cache:\n  strict: false"));
        assertFalse(cacheYml.contains("rocketmq:"));

        String mqPom = ScaffoldMqWriter.withMqDependencies(pom, true);
        assertTrue(mqPom.contains("rocketmq-spring-boot-starter"));
        assertFalse(mqPom.contains("spring-boot-starter-data-redis"));
        String mqYml = ScaffoldMqWriter.withMqYml(yml, true, PROJECT);
        assertTrue(mqYml.contains("rocketmq:\n  name-server:"));
        assertTrue(mqYml.contains("auto-create-topic: false"));
        assertFalse(mqYml.contains("management:\n  health:\n    redis:"));
    }

    @Test
    @DisplayName("compose：按开关追加 Redis 与 RocketMQ 容器")
    void compose条件追加() {
        String base = "services:\n  mysql:\n    image: mysql:8.0\n"
                + "    environment:\n      SERVER_PORT: \"8080\"\nvolumes:\n  mysql-data:\n";
        String both = ScaffoldMqWriter.withMiddlewareCompose(base, true, true, PROJECT);
        assertTrue(both.contains("  redis:\n    image: redis:7-alpine"));
        assertTrue(both.contains("  namesrv:\n    image: apache/rocketmq:5.3.1"));
        assertTrue(both.contains("  broker:\n    image: apache/rocketmq:5.3.1"));
        assertTrue(both.contains("REDIS_HOST: redis"));
        assertTrue(both.contains("RMQ_NAMESRV: namesrv:9876"));
        assertTrue(both.contains("autoCreateTopicEnable=false"));
        assertTrue(both.contains("  redis-data:\n") && both.contains("  broker-data:\n"));
    }

    @Test
    @DisplayName("缓存 Writer：三防、降级、Lua 原子锁与限流外化")
    void 缓存关键红线() {
        String svc = ScaffoldCacheWriter.redisCacheServiceJava(PKG);
        assertTrue(svc.contains("NULL_MARKER"), "空值占位须可 JSON 往返，不能用 new Object()");
        assertTrue(svc.contains("jitterMaxSeconds"), "TTL 随机抖动防雪崩");
        assertTrue(svc.contains("redisLock.tryLock"), "单飞互斥锁防击穿");
        assertTrue(svc.contains("redisTemplate.scan("), "批量失效须用 SCAN 而非 KEYS *");
        String fallback = ScaffoldCacheWriter.cacheFallbackJava(PKG);
        assertTrue(fallback.contains("X-Cache-Degraded"));
        assertTrue(fallback.contains("RedisConnectionFailureException"));
        String lock = ScaffoldCacheWriter.redisLockJava(PKG);
        assertTrue(lock.contains("'NX', 'PX'") && lock.contains("redis.call('get', KEYS[1]) == ARGV[1]"));
        assertFalse(lock.contains("DefaultRedisScript.of(ACQUIRE_SCRIPT")
                        || lock.contains("DefaultRedisScript.of(RELEASE_SCRIPT"),
                "Boot 3.2.5 / Spring Data Redis 3.2.x 无 DefaultRedisScript.of() 静态工厂");
        assertTrue(lock.contains("new org.springframework.data.redis.core.script.DefaultRedisScript<>"));
        String rl = ScaffoldCacheWriter.redisRateLimitCounterJava(PKG);
        assertTrue(rl.contains("redis.call('INCR',KEYS[1])")
                && rl.contains("redis.call('EXPIRE',KEYS[1],ARGV[1])"), "INCR+EXPIRE 须合并为单条 Lua");
        assertTrue(rl.contains("AuthContextFilter.RateLimitCounter"));
    }

    @Test
    @DisplayName("消息 Writer：事务回查查台账、消费幂等唯一索引、死信、Topic 预创建分号类路径")
    void 消息关键红线() {
        String listener = ScaffoldMqWriter.mqTransactionListenerJava(PKG);
        assertTrue(listener.contains("tx_local_message"), "回查必须查本地事务台账，禁止查业务表");
        assertTrue(listener.contains("RocketMQLocalTransactionState.UNKNOWN"), "中间态必须返回 UNKNOWN");
        String store = ScaffoldMqWriter.mqIdempotentStoreJava(PKG);
        assertTrue(store.contains("DuplicateKeyException"), "消费幂等须由唯一索引兜底");
        assertTrue(store.contains("sys_mq_message"));
        String consumer = ScaffoldMqWriter.mqConsumerBaseJava(PKG);
        assertTrue(consumer.contains("MDC.put(\"traceId\"") && consumer.contains("MDC.remove(\"traceId\")"));
        assertTrue(consumer.contains("deadLetterService.save"));
        String ddl = ScaffoldMqWriter.mqMessageDdlSql();
        assertTrue(ddl.contains("UNIQUE KEY uk_msg_id") && ddl.contains("UNIQUE KEY uk_biz_key"));
        assertTrue(ddl.contains("CREATE TABLE IF NOT EXISTS tx_local_message"), "与 V9.31 共用本地消息表");
        String sh = ScaffoldMqWriter.initTopicsSh(PREFIX);
        assertTrue(sh.contains("updateTopic"), "必须预创建 Topic（坑库 N+29）");
        assertTrue(sh.contains("$RMQ_WIN/conf;$RMQ_WIN/lib/*"), "Git Bash 下必须用分号类路径");
        assertTrue(sh.contains("org.apache.rocketmq.tools.command.MQAdminStartup"));
    }
}
