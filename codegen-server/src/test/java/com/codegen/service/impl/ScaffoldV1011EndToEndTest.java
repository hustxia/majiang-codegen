package com.codegen.service.impl;

import com.codegen.config.GenOutputProperties;
import com.codegen.dto.GenScaffoldDTO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * V10.11 端到端契约：真实调用 scaffold 生成多棵产物树，钉死零 diff 与能力包齐全。
 * 不连数据库、不启 Spring（反射注入 outputProperties，projectId 留空绕开 i18n 查询）。
 */
class ScaffoldV1011EndToEndTest {

    private GenScaffoldServiceImpl service(Path backendRoot, Path frontendRoot) throws Exception {
        GenScaffoldServiceImpl svc = new GenScaffoldServiceImpl();
        GenOutputProperties props = new GenOutputProperties();
        props.setBackendRoot(backendRoot.toString());
        props.setFrontendRoot(frontendRoot.toString());
        Field f = GenScaffoldServiceImpl.class.getDeclaredField("outputProperties");
        f.setAccessible(true);
        f.set(svc, props);
        return svc;
    }

    private GenScaffoldDTO dto(String suffix, boolean cache, boolean mq) {
        GenScaffoldDTO d = new GenScaffoldDTO();
        d.setProjectName("v1011demo");
        d.setRootPackage("com.v1011demo");
        // 模块名必须固定：README/pom 含模块名，若随 suffix 变化则零 diff 对比失真；隔离靠不同临时根目录
        d.setBackendModule("server");
        d.setFrontendModule("web");
        d.setCacheEnabled(cache);
        d.setMqEnabled(mq);
        d.setGenDeploy(true);
        d.setTestEnabled(true);
        d.setWithFrontend(false);
        d.setServerPort(8080);
        return d;
    }

    private Path generate(String suffix, Boolean cache, Boolean mq) throws Exception {
        Path tmp = Files.createTempDirectory("v1011-" + suffix + "-");
        Path backend = tmp.resolve("backend");
        Path frontend = tmp.resolve("frontend");
        GenScaffoldDTO d = dto(suffix, false, false);
        d.setCacheEnabled(cache);
        d.setMqEnabled(mq);
        service(backend, frontend).scaffold(d);
        return backend.resolve("server");
    }

    private Map<String, String> sha256Tree(Path root) throws Exception {
        Map<String, String> out = new HashMap<>();
        try (Stream<Path> walk = Files.walk(root)) {
            for (Path p : walk.filter(Files::isRegularFile).toList()) {
                String rel = root.relativize(p).toString().replace('\\', '/');
                out.put(rel, sha256(Files.readAllBytes(p)));
            }
        }
        return out;
    }

    private static String sha256(byte[] bytes) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        byte[] digest = md.digest(bytes);
        StringBuilder sb = new StringBuilder();
        for (byte b : digest) {
            sb.append(String.format("%02x", b & 0xff));
        }
        return sb.toString();
    }

    @Test
    @DisplayName("双 OFF 与不传开关逐字节一致，且无任何 V10.11 文件")
    void 双关零diff() throws Exception {
        Path offExplicit = generate("off", false, false);
        Path offDefault = generate("def", null, null);
        Map<String, String> a = sha256Tree(offExplicit);
        Map<String, String> b = sha256Tree(offDefault);
        assertEquals(a.keySet(), b.keySet(), "双 OFF 文件集合应一致");
        for (String rel : a.keySet()) {
            assertEquals(a.get(rel), b.get(rel), "双 OFF 文件 " + rel + " 应逐字节一致");
        }
        assertTrue(a.keySet().stream().noneMatch(r -> r.contains("/common/cache/") || r.contains("/common/mq/")));
        assertFalse(a.containsKey("db/mq_message.sql"));
        assertFalse(a.containsKey("scripts/init-topics.sh"));
        String compose = Files.readString(offExplicit.resolve("docker-compose.yml"), StandardCharsets.UTF_8);
        assertFalse(compose.contains("redis:7-alpine") || compose.contains("apache/rocketmq"));
    }

    @Test
    @DisplayName("单开关 ON：OFF 侧文件与基线逐字节一致")
    void 单开独立() throws Exception {
        Path base = generate("base2", false, false);
        Path cacheOnly = generate("cache", true, false);
        Path mqOnly = generate("mq", false, true);
        Map<String, String> a = sha256Tree(base);
        Map<String, String> c = sha256Tree(cacheOnly);
        Map<String, String> m = sha256Tree(mqOnly);

        // pom.xml / application.yml / docker-compose.yml 是开关显式条件注入点，其余基线文件必须逐字节不变
        Set<String> conditional = Set.of("pom.xml", "src/main/resources/application.yml", "docker-compose.yml");
        for (String rel : a.keySet()) {
            if (!conditional.contains(rel)) {
                if (c.containsKey(rel)) {
                    assertEquals(a.get(rel), c.get(rel), "cacheOnly 下基线文件 " + rel + " 不得变化");
                }
                if (m.containsKey(rel)) {
                    assertEquals(a.get(rel), m.get(rel), "mqOnly 下基线文件 " + rel + " 不得变化");
                }
            }
        }
        assertFalse(Files.readString(cacheOnly.resolve("pom.xml"), StandardCharsets.UTF_8)
                .contains("rocketmq-spring-boot-starter"), "cacheOnly 不得注入 MQ 依赖");
        assertFalse(Files.readString(mqOnly.resolve("src/main/resources/application.yml"), StandardCharsets.UTF_8)
                .contains("REDIS_HOST"), "mqOnly 不得注入 Redis 配置");
        assertFalse(Files.readString(mqOnly.resolve("docker-compose.yml"), StandardCharsets.UTF_8)
                .contains("redis:7-alpine"), "mqOnly 不得注入 Redis 容器");
        Set<String> cacheAdded = new HashSet<>(c.keySet());
        cacheAdded.removeAll(a.keySet());
        assertTrue(cacheAdded.stream().allMatch(r -> r.contains("/common/cache/")),
                "cacheOnly 只应新增 common/cache 下文件，实际: " + cacheAdded);
        Set<String> mqAdded = new HashSet<>(m.keySet());
        mqAdded.removeAll(a.keySet());
        assertTrue(mqAdded.stream().allMatch(r -> r.contains("/common/mq/")
                        || r.equals("db/mq_message.sql") || r.equals("scripts/init-topics.sh")
                        || r.equals("src/test/resources/schema/mq_message.sql")),
                "mqOnly 只应新增消息包文件，实际: " + mqAdded);
    }

    @Test
    @DisplayName("双开：能力包文件齐全、无占位符残留、组合联动生效")
    void 双开齐全() throws Exception {
        Path both = generate("both", true, true);
        String pkg = "src/main/java/com/v1011demo/common/";
        for (String f : new String[]{"cache/CacheConfig.java", "cache/CacheKeyBuilder.java",
                "cache/CacheFallback.java", "cache/RedisCacheService.java", "cache/RedisLock.java",
                "cache/RedisRateLimitCounter.java", "cache/CacheInvalidateListener.java",
                "mq/MqTopics.java", "mq/MqProducer.java", "mq/MqTransactionListener.java",
                "mq/MqIdempotentStore.java", "mq/MqConsumerBase.java", "mq/MqDeadLetterService.java"}) {
            assertTrue(Files.exists(both.resolve(pkg + f)), "缺少生成文件: " + f);
        }
        assertTrue(Files.exists(both.resolve("db/mq_message.sql")));
        assertTrue(Files.exists(both.resolve("scripts/init-topics.sh")));
        String yml = Files.readString(both.resolve("src/main/resources/application.yml"), StandardCharsets.UTF_8);
        assertTrue(yml.contains("redis:") && yml.contains("rocketmq:") && yml.contains("enabled: false"));
        String compose = Files.readString(both.resolve("docker-compose.yml"), StandardCharsets.UTF_8);
        assertTrue(compose.contains("redis:7-alpine") && compose.contains("namesrv:") && compose.contains("broker:"));

        // 双开的组合能力：缓存失效广播 + 消息广播失效缓存
        assertTrue(Files.readString(both.resolve(pkg + "cache/CacheInvalidateListener.java"), StandardCharsets.UTF_8)
                .contains("@RocketMQMessageListener"));
        assertTrue(Files.readString(both.resolve(pkg + "mq/MqProducer.java"), StandardCharsets.UTF_8)
                .contains("publishCacheInvalidate"));
        // 无模板占位符残留
        try (Stream<Path> walk = Files.walk(both.resolve("src/main/java"))) {
            for (Path p : walk.filter(x -> x.toString().endsWith(".java")).toList()) {
                String src = Files.readString(p, StandardCharsets.UTF_8);
                assertFalse(src.contains("__PKG__") || src.contains("%s.common."),
                        "生成 Java 残留占位符: " + p);
            }
        }
    }
}
