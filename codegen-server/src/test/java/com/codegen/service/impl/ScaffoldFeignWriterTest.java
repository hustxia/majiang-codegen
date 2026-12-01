package com.codegen.service.impl;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * V9.31「Spring Cloud 全栈打通与分布式事务」Feign / 网关鉴权容错产物测试。
 *
 * <p>纯字符串工厂单测，不连库、不起 Spring；同时锁住坑库要点，防止生成模板回退。
 */
class ScaffoldFeignWriterTest {

    @Test
    void feign客户端生成包含注解降级类与服务名拼接() {
        String code = ScaffoldFeignWriter.feignClientJava("com.demo", "shop", "order", "Order");
        assertTrue(code.contains("@FeignClient"), "必须带 @FeignClient 注解");
        assertTrue(code.contains("fallback"), "必须引用 fallback 降级类");
        assertTrue(code.contains("configuration = FeignTimeoutConfig.class"), "必须显式挂载超时配置（坑库）");
        assertTrue(code.contains("@GetMapping"), "必须含 @GetMapping 示例方法");
        assertTrue(code.contains("@PostMapping"), "必须含 @PostMapping 示例方法");
        assertTrue(code.contains("shop-order"), "服务名必须是 stem-serviceName 拼接");
        assertTrue(code.contains("/api/order"), "path 必须是 /api/serviceName");
        assertTrue(code.contains("OrderClient"), "接口名必须按 entity 命名");
        assertFalse(code.contains("%s"), "所有占位符必须被替换");
    }

    @Test
    void feign降级类生成包含组件注解与中文提示() {
        String code = ScaffoldFeignWriter.feignFallbackJava("com.demo", "shop", "order", "Order");
        assertTrue(code.contains("@Component"), "降级类必须注册为 Spring Bean");
        assertTrue(code.contains("implements OrderClient"), "降级类必须实现对应 Feign 客户端");
        assertTrue(code.contains("Result.fail"), "必须返回 Result.fail 结构");
        assertTrue(code.contains("降级"), "必须含中文降级提示");
        assertFalse(code.contains("%s"), "所有占位符必须被替换");
    }

    @Test
    void feign超时配置生成包含超时数字与重试器() {
        String code = ScaffoldFeignWriter.feignTimeoutConfigJava("com.demo");
        assertTrue(code.contains("3000"), "connectTimeout 必须是 3000");
        assertTrue(code.contains("10000"), "readTimeout 必须是 10000");
        assertTrue(code.contains("Retryer"), "必须配置指数退避 Retryer");
        assertTrue(code.contains("@Configuration"), "必须是 Spring 配置类");
    }

    @Test
    void 网关鉴权过滤器生成包含用户头与全局过滤器() {
        String code = ScaffoldFeignWriter.gatewayAuthFilterJava("com.demo");
        assertTrue(code.contains("X-User-Id"), "必须下发 X-User-Id Header");
        assertTrue(code.contains("GlobalFilter"), "必须是网关 GlobalFilter");
        assertTrue(code.contains("/auth/login"), "必须排除登录白名单");
        assertTrue(code.contains("JWT"), "必须注释说明生产环境需接 JWT 校验");
    }

    @Test
    void 用户上下文生成包含用户头与ThreadLocal() {
        String code = ScaffoldFeignWriter.userContextHeaderJava("com.demo");
        assertTrue(code.contains("X-User-Id"), "必须从 X-User-Id 请求头读取");
        assertTrue(code.contains("ThreadLocal"), "必须用 ThreadLocal 存上下文");
        assertTrue(code.contains("getUserId"), "必须提供 static getUserId()");
        assertTrue(code.contains("clear"), "必须提供 clear() 防止内存泄漏");
    }

    @Test
    void feign鉴权拦截器生成包含拦截器与用户头() {
        String code = ScaffoldFeignWriter.feignAuthInterceptorJava("com.demo");
        assertTrue(code.contains("RequestInterceptor"), "必须是 Feign RequestInterceptor");
        assertTrue(code.contains("X-User-Id"), "必须透传 X-User-Id");
        assertTrue(code.contains("RequestContextHolder"), "必须从当前请求上下文读取");
    }

    @Test
    void 容错配置生成包含熔断与连接超时() {
        String yml = ScaffoldFeignWriter.resilienceYml("shop");
        assertTrue(yml.contains("circuitbreaker"), "必须配置 Resilience4j 熔断器");
        assertTrue(yml.contains("connectTimeout"), "必须配置 Feign 连接超时");
        assertTrue(yml.contains("bulkhead"), "必须配置舱壁隔离");
        assertTrue(yml.contains("timelimit"), "必须配置时间限制");
        assertTrue(yml.contains("shopService:"), "实例名必须按 stem 命名");
        assertFalse(yml.contains("%s"), "所有占位符必须被替换");
    }
}
