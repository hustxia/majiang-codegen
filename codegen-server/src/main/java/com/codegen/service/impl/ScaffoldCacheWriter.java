package com.codegen.service.impl;

/**
 * V10.11 Redis 缓存能力包产物字符串工厂：纯静态方法集合，无实例状态。
 *
 * <p>所有生成物遵循三条契约：
 * 1. 平台自身不引入 Redis 依赖（本类只产出生成物源码文本）；
 * 2. 可选 Redis 默认不参与 /actuator/health 聚合，连接异常降级 DB（坑库「微服务拆分 9」）；
 * 3. Boot 3.2.5 使用 spring.data.redis.* 与 GenericJackson2JsonRedisSerializer。
 */
final class ScaffoldCacheWriter {

    private ScaffoldCacheWriter() {
    }

    /** 条件追加 pom 依赖；cacheOn=false 时原样返回，保证零 diff。 */
    static String withCacheDependencies(String pomXml, boolean cacheOn) {
        if (!cacheOn || pomXml == null) {
            return pomXml;
        }
        int idx = pomXml.lastIndexOf("</dependencies>");
        if (idx < 0) {
            return pomXml;
        }
        // 必须插在顶层 <dependencies> 内，不能匹配 dependencyManagement 里第一个 </dependencies>
        String deps = "        <!-- V10.11 Redis 缓存能力包：版本由 Spring Boot 3.2.5 BOM 管理 -->\n"
                + "        <dependency>\n"
                + "            <groupId>org.springframework.boot</groupId>\n"
                + "            <artifactId>spring-boot-starter-data-redis</artifactId>\n"
                + "        </dependency>\n"
                + "        <dependency>\n"
                + "            <groupId>org.springframework.boot</groupId>\n"
                + "            <artifactId>spring-boot-starter-cache</artifactId>\n"
                + "        </dependency>\n";
        return pomXml.substring(0, idx) + deps + "    " + pomXml.substring(idx);
    }

    /** 条件追加 application.yml 配置段；cacheOn=false 时原样返回，保证零 diff。 */
    static String withCacheYml(String yml, boolean cacheOn, String project) {
        if (!cacheOn || yml == null) {
            return yml;
        }
        String prefix = normalizedPrefix(project);
        String springBlock = "  data:\n"
                + "    # V10.11 Redis 缓存：Boot 3.x 前缀为 spring.data.redis（非 spring.redis）\n"
                + "    redis:\n"
                + "      host: ${REDIS_HOST:127.0.0.1}\n"
                + "      port: ${REDIS_PORT:6379}\n"
                + "      password: ${REDIS_PASSWORD:}\n"
                + "      database: ${REDIS_DB:0}\n"
                + "      timeout: 2s\n"
                + "      lettuce:\n"
                + "        pool:\n"
                + "          max-active: 16\n"
                + "          max-idle: 8\n"
                + "          min-idle: 2\n"
                + "  cache:\n"
                + "    type: redis\n"
                + "    redis:\n"
                + "      time-to-live: 300s\n"
                + "      key-prefix: \"" + prefix + ":cache:\"\n"
                + "      use-key-prefix: false\n"
                + "      cache-null-values: true\n";
        String tailBlock = "\n# V10.11 Redis 缓存能力包\n"
                + "cache:\n"
                + "  strict: false                 # false=Redis 不可用降级直查 DB；true=纳入健康判定\n"
                + "  jitter-max-seconds: 60        # TTL 随机抖动，防雪崩\n"
                + "  null-ttl-seconds: 30          # 空值短 TTL，防穿透\n"
                + "management:\n"
                + "  health:\n"
                + "    # 可选加速层不参与 /actuator/health 聚合，避免无 Redis 时拖垮网关（坑库 微服务拆分 9）\n"
                + "    redis:\n"
                + "      enabled: false\n";
        return yml.replaceFirst("(?m)^spring:\\n",
                java.util.regex.Matcher.quoteReplacement("spring:\n" + springBlock)) + tailBlock;
    }

    /** 缓存键前缀生成：统一小写、去下划线以外的非字母数字字符，避免多服务共享 Redis 时键冲突。 */
    static String normalizedPrefix(String project) {
        String p = project == null ? "app" : project.toLowerCase(java.util.Locale.ROOT);
        return p.replaceAll("[^a-z0-9_-]", "-");
    }

    static String cacheConfigJava(String pkg) {
        return """
                package %s.common.cache;

                import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
                import org.springframework.context.annotation.Bean;
                import org.springframework.context.annotation.Configuration;
                import org.springframework.data.redis.cache.RedisCacheConfiguration;
                import org.springframework.data.redis.cache.RedisCacheManager;
                import org.springframework.data.redis.connection.RedisConnectionFactory;
                import org.springframework.data.redis.core.RedisTemplate;
                import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
                import org.springframework.data.redis.serializer.RedisSerializationContext;
                import org.springframework.data.redis.serializer.StringRedisSerializer;

                import java.time.Duration;

                /**
                 * V10.11 Redis 缓存配置：JSON 序列化带类型信息，避免取出 LinkedHashMap 引发 ClassCastException。
                 * 使用 spring.data.redis.*（Boot 3.2.5），不依赖 Redisson。
                 */
                @Configuration
                public class CacheConfig {

                    @Bean
                    @ConditionalOnMissingBean(name = "redisTemplate")
                    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory factory) {
                        RedisTemplate<String, Object> template = new RedisTemplate<>();
                        template.setConnectionFactory(factory);
                        template.setKeySerializer(new StringRedisSerializer());
                        template.setHashKeySerializer(new StringRedisSerializer());
                        template.setValueSerializer(new GenericJackson2JsonRedisSerializer());
                        template.setHashValueSerializer(new GenericJackson2JsonRedisSerializer());
                        template.afterPropertiesSet();
                        return template;
                    }

                    @Bean
                    @ConditionalOnMissingBean(org.springframework.cache.CacheManager.class)
                    public RedisCacheManager cacheManager(RedisConnectionFactory factory) {
                        RedisCacheConfiguration defaults = RedisCacheConfiguration.defaultCacheConfig()
                                .entryTtl(Duration.ofSeconds(300))
                                .serializeKeysWith(RedisSerializationContext.SerializationPair
                                        .fromSerializer(new StringRedisSerializer()))
                                .serializeValuesWith(RedisSerializationContext.SerializationPair
                                        .fromSerializer(new GenericJackson2JsonRedisSerializer()))
                                .disableCachingNullValues();
                        return RedisCacheManager.builder(factory).cacheDefaults(defaults).build();
                    }
                }
                """.formatted(pkg);
    }

    static String cacheKeyBuilderJava(String pkg, String prefix) {
        return """
                package %s.common.cache;

                /** V10.11 缓存键统一构造：禁止手写字符串，避免多服务/多表键漂移。 */
                public final class CacheKeyBuilder {

                    private final String prefix;

                    public CacheKeyBuilder(@org.springframework.beans.factory.annotation.Value(
                            "${spring.cache.redis.key-prefix:%s:cache:}") String prefix) {
                        this.prefix = prefix;
                    }

                    public String of(String region, Object id) {
                        return prefix + region + ":" + id;
                    }

                    public String of(String region) {
                        return prefix + region;
                    }

                    public String lock(String biz, Object id) {
                        return prefix.replace(":cache:", ":lock:") + biz + ":" + id;
                    }

                    public String rateLimit(String api, String ip) {
                        return prefix.replace(":cache:", ":rl:") + api + ":" + ip;
                    }

                    public String prefix() {
                        return prefix;
                    }
                }
                """.formatted(pkg, prefix);
    }

    static String cacheFallbackJava(String pkg) {
        return """
                package %s.common.cache;

                import jakarta.servlet.http.HttpServletResponse;
                import org.slf4j.Logger;
                import org.slf4j.LoggerFactory;
                import org.springframework.data.redis.RedisConnectionFailureException;
                import org.springframework.data.redis.RedisSystemException;
                import org.springframework.stereotype.Component;
                import org.springframework.web.context.request.RequestContextHolder;
                import org.springframework.web.context.request.ServletRequestAttributes;

                import java.util.function.Supplier;

                /**
                 * V10.11 缓存降级边界：可选 Redis 不可用时直查 DB，主流程不中断。
                 * 通过响应头 X-Cache-Degraded: true 暴露降级事实；日志按采样输出防刷屏。
                 */
                @Component
                public class CacheFallback {

                    private static final Logger log = LoggerFactory.getLogger(CacheFallback.class);
                    private static final long LOG_INTERVAL_MS = 10_000L;
                    private volatile long lastWarnAt = 0L;

                    public <T> T run(Supplier<T> dbLoader, String op) {
                        long now = System.currentTimeMillis();
                        if (now - lastWarnAt > LOG_INTERVAL_MS) {
                            lastWarnAt = now;
                            log.warn("[cache-degraded] op={} fallback to DB, redis unavailable", op);
                        }
                        markDegraded();
                        return dbLoader.get();
                    }

                    public boolean isCacheAvailable() {
                        return lastWarnAt == 0L || System.currentTimeMillis() - lastWarnAt > LOG_INTERVAL_MS;
                    }

                    private void markDegraded() {
                        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
                        if (attrs != null) {
                            HttpServletResponse resp = attrs.getResponse();
                            if (resp != null && !resp.isCommitted()) {
                                resp.setHeader("X-Cache-Degraded", "true");
                            }
                        }
                    }

                    public static boolean isRedisFailure(Throwable t) {
                        return t instanceof RedisConnectionFailureException
                                || t instanceof RedisSystemException
                                || (t.getCause() != null && isRedisFailure(t.getCause()));
                    }
                }
                """.formatted(pkg);
    }

    static String redisCacheServiceJava(String pkg) {
        return """
                package %s.common.cache;

                import org.springframework.beans.factory.annotation.Value;
                import org.springframework.dao.QueryTimeoutException;
                import org.springframework.data.redis.core.RedisTemplate;
                import org.springframework.stereotype.Service;

                import java.time.Duration;
                import java.util.List;
                import java.util.Random;
                import java.util.Set;
                import java.util.function.Supplier;

                /**
                 * V10.11 Cache-Aside 缓存服务：
                 * 1. 穿透：空结果写短 TTL 占位对象；
                 * 2. 雪崩：TTL 叠加随机抖动；
                 * 3. 击穿：未命中时由 RedisLock 单飞回源，其余线程等待后重读；
                 * 4. 一致性：先更新 DB 后删缓存（删除失败由调用方发失效消息补偿）。
                 */
                @Service
                public class RedisCacheService {

                    private static final String NULL_MARKER = "__CACHE_NULL__";
                    private final RedisTemplate<String, Object> redisTemplate;
                    private final CacheFallback fallback;
                    private final RedisLock redisLock;
                    private final Random random = new Random();

                    @Value("${cache.strict:false}")
                    private boolean strict;
                    @Value("${cache.jitter-max-seconds:60}")
                    private long jitterMaxSeconds;
                    @Value("${cache.null-ttl-seconds:30}")
                    private long nullTtlSeconds;

                    public RedisCacheService(RedisTemplate<String, Object> redisTemplate,
                                             CacheFallback fallback, RedisLock redisLock) {
                        this.redisTemplate = redisTemplate;
                        this.fallback = fallback;
                        this.redisLock = redisLock;
                    }

                    @SuppressWarnings("unchecked")
                    public <T> T get(String key, Class<T> type, Supplier<T> loader) {
                        try {
                            Object cached = redisTemplate.opsForValue().get(key);
                            if (cached != null) {
                                return NULL_MARKER.equals(cached) ? null : (T) cached;
                            }
                            String lockKey = key + ":singleflight";
                            String token = java.util.UUID.randomUUID().toString();
                            if (redisLock.tryLock(lockKey, token, 5)) {
                                try {
                                    cached = redisTemplate.opsForValue().get(key);
                                    if (cached != null) {
                                        return NULL_MARKER.equals(cached) ? null : (T) cached;
                                    }
                                    T value = loader.get();
                                    if (value == null) {
                                        set(key, NULL_MARKER, nullTtlSeconds);
                                    } else {
                                        set(key, value, 300);
                                    }
                                    return value;
                                } finally {
                                    redisLock.unlock(lockKey, token);
                                }
                            }
                            // 未抢到单飞锁：短暂等待后重读缓存，仍空则降级 DB
                            Thread.sleep(30);
                            cached = redisTemplate.opsForValue().get(key);
                            if (cached != null) {
                                return NULL_MARKER.equals(cached) ? null : (T) cached;
                            }
                            return fallback.run(loader, "singleflight.wait");
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                            return loadStrictOrFallback(key, loader);
                        } catch (RuntimeException e) {
                            if (strict || !CacheFallback.isRedisFailure(e) && !(e instanceof QueryTimeoutException)) {
                                throw e;
                            }
                            return fallback.run(loader, "cache.get");
                        }
                    }

                    private <T> T loadStrictOrFallback(String key, Supplier<T> loader) {
                        return strict ? loader.get() : fallback.run(loader, "cache.interrupt");
                    }

                    public void set(String key, Object value, long ttlSeconds) {
                        long jitter = jitterMaxSeconds > 0 ? random.nextLong(jitterMaxSeconds + 1) : 0L;
                        redisTemplate.opsForValue().set(key, value, Duration.ofSeconds(Math.max(1, ttlSeconds + jitter)));
                    }

                    public boolean setIfAbsent(String key, Object value, long ttlSeconds) {
                        return Boolean.TRUE.equals(redisTemplate.opsForValue()
                                .setIfAbsent(key, value, Duration.ofSeconds(Math.max(1, ttlSeconds))));
                    }

                    /** 先 DB 后删缓存；删除失败抛异常时由调用方发 CacheInvalidateEvent 补偿。 */
                    public void evict(String key) {
                        redisTemplate.delete(key);
                    }

                    /** SCAN 游标批量失效，禁止 KEYS *（大数据量会阻塞 Redis 主线程）。 */
                    public long evictByPrefix(String prefix) {
                        long removed = 0L;
                        org.springframework.data.redis.core.Cursor<String> cursor = redisTemplate.scan(
                                org.springframework.data.redis.core.ScanOptions.scanOptions()
                                        .match(prefix + "*").count(200).build());
                        try {
                            while (cursor.hasNext()) {
                                String key = cursor.next();
                                if (Boolean.TRUE.equals(redisTemplate.delete(key))) {
                                    removed++;
                                }
                            }
                        } finally {
                            cursor.close();
                        }
                        return removed;
                    }
                }
                """.formatted(pkg);
    }

    static String redisLockJava(String pkg) {
        return """
                package %s.common.cache;

                import org.springframework.data.redis.core.StringRedisTemplate;
                import org.springframework.stereotype.Component;

                import java.time.Duration;
                import java.util.Collections;
                import java.util.UUID;

                /**
                 * V10.11 分布式锁：Lua 原子 SET NX PX 与 Lua 校验持有者 token 后删除，
                 * 避免「两步之间崩溃留下永不过期 key」与「误删他人锁」。
                 */
                @Component
                public class RedisLock {

                    private static final String ACQUIRE_SCRIPT =
                            "if redis.call('set', KEYS[1], ARGV[1], 'NX', 'PX', ARGV[2]) then return 1 else return 0 end";
                    private static final String RELEASE_SCRIPT =
                            "if redis.call('get', KEYS[1]) == ARGV[1] then return redis.call('del', KEYS[1]) else return 0 end";

                    private final StringRedisTemplate stringRedisTemplate;

                    public RedisLock(StringRedisTemplate stringRedisTemplate) {
                        this.stringRedisTemplate = stringRedisTemplate;
                    }

                    public boolean tryLock(String key, String token, long ttlSeconds) {
                        // Boot 3.2.5 / Spring Data Redis 3.2.x 无 DefaultRedisScript.of() 静态工厂，用构造器
                        Long ok = stringRedisTemplate.execute(
                                new org.springframework.data.redis.core.script.DefaultRedisScript<>(ACQUIRE_SCRIPT, Long.class),
                                Collections.singletonList(key), token, String.valueOf(Math.max(1, ttlSeconds) * 1000L));
                        return Long.valueOf(1L).equals(ok);
                    }

                    public boolean tryLock(String key, long ttlSeconds) {
                        return tryLock(key, UUID.randomUUID().toString(), ttlSeconds);
                    }

                    public boolean unlock(String key, String token) {
                        Long ok = stringRedisTemplate.execute(
                                new org.springframework.data.redis.core.script.DefaultRedisScript<>(RELEASE_SCRIPT, Long.class),
                                Collections.singletonList(key), token);
                        return Long.valueOf(1L).equals(ok);
                    }

                    /** 模板方法：保证业务异常时锁一定释放。 */
                    public <T> T withLock(String key, long ttlSeconds, java.util.concurrent.Callable<T> action) throws Exception {
                        String token = UUID.randomUUID().toString();
                        if (!tryLock(key, token, ttlSeconds)) {
                            throw new IllegalStateException("lock busy: " + key);
                        }
                        try {
                            return action.call();
                        } finally {
                            unlock(key, token);
                        }
                    }
                }
                """.formatted(pkg);
    }

    /** 仅 withAuth=true 且缓存开关开时生成：落地 ScaffoldPomWriter:741 注释中的 Lua 限流方案。 */
    static String redisRateLimitCounterJava(String pkg) {
        return """
                package %s.common.cache;

                import org.springframework.data.redis.core.StringRedisTemplate;
                import org.springframework.data.redis.core.script.DefaultRedisScript;
                import org.springframework.stereotype.Component;

                import java.util.Collections;
                import java.util.List;

                /**
                 * V10.11 分布式限流计数器：实现 AuthContextFilter.RateLimitCounter，
                 * 自动接管默认内存实现；INCR + EXPIRE 合并为单条 Lua 原子脚本，
                 * 避免两步之间崩溃留下永不过期 key（坑库/ScaffoldPomWriter 注释方案落地）。
                 */
                @Component
                public class RedisRateLimitCounter implements %s.common.config.AuthContextFilter.RateLimitCounter {

                    private static final String LIMIT_SCRIPT =
                            "local n=redis.call('INCR',KEYS[1]); "
                            + "if n==1 then redis.call('EXPIRE',KEYS[1],ARGV[1]) end; "
                            + "local p=redis.call('PTTL',KEYS[1]); "
                            + "return {n, p}";

                    private final StringRedisTemplate stringRedisTemplate;

                    public RedisRateLimitCounter(StringRedisTemplate stringRedisTemplate) {
                        this.stringRedisTemplate = stringRedisTemplate;
                    }

                    @Override
                    public long tryAcquire(String key, int maxRequests, long windowSeconds) {
                        List<Long> res = stringRedisTemplate.execute(
                                new DefaultRedisScript<>(LIMIT_SCRIPT, List.class),
                                Collections.singletonList(key), String.valueOf(Math.max(1, windowSeconds)));
                        if (res == null || res.size() < 2) {
                            return 0L;
                        }
                        long count = res.get(0);
                        if (count <= maxRequests) {
                            return 0L;
                        }
                        long pttl = res.get(1);
                        return Math.max(1L, (pttl + 999L) / 1000L);
                    }
                }
                """.formatted(pkg, pkg);
    }

    /** 仅 cacheEnabled && mqEnabled 生成：消费缓存失效广播，天然幂等（重复删无副作用）。 */
    static String cacheInvalidateListenerJava(String pkg, String invalidateTopic, String invalidateGroup) {
        return """
                package %s.common.cache;

                import com.fasterxml.jackson.databind.JsonNode;
                import com.fasterxml.jackson.databind.ObjectMapper;
                import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
                import org.apache.rocketmq.spring.core.RocketMQListener;
                import org.slf4j.Logger;
                import org.slf4j.LoggerFactory;
                import org.springframework.stereotype.Component;

                /**
                 * V10.11 多实例缓存失效：写操作发失效消息，各实例消费后删除本实例关联的 Redis key。
                 * 失效操作天然幂等，无需额外消费幂等表。
                 */
                @Component
                @RocketMQMessageListener(topic = "%s", consumerGroup = "%s")
                public class CacheInvalidateListener implements RocketMQListener<String> {

                    private static final Logger log = LoggerFactory.getLogger(CacheInvalidateListener.class);
                    private final RedisCacheService cacheService;
                    private final ObjectMapper objectMapper = new ObjectMapper();

                    public CacheInvalidateListener(RedisCacheService cacheService) {
                        this.cacheService = cacheService;
                    }

                    @Override
                    public void onMessage(String message) {
                        try {
                            JsonNode node = objectMapper.readTree(message);
                            String keyPrefix = node.path("keyPrefix").asText("");
                            if (!keyPrefix.isBlank()) {
                                long removed = cacheService.evictByPrefix(keyPrefix);
                                log.info("[cache-invalidate] prefix={} removed={}", keyPrefix, removed);
                            }
                        } catch (Exception e) {
                            log.error("[cache-invalidate] bad message: {}", message, e);
                        }
                    }
                }
                """.formatted(pkg, invalidateTopic, invalidateGroup);
    }
}
