package com.codegen.service.impl;

/**
 * V9.31「Spring Cloud 全栈打通与分布式事务」Feign / 网关鉴权容错产物字符串工厂。
 *
 * <p>纯函数集合，无实例状态；全部方法为 static 返回 String，风格对齐 {@link ScaffoldOpsWriter}。
 * 生成内容中的坑库提示均来自实测：裸 Feign 无超时会级联雪崩、网关 Header 可伪造需内网隔离等。
 */
final class ScaffoldFeignWriter {

    /** Feign 客户端接口：显式声明 fallback 与超时配置，避免裸 Feign 级联雪崩。 */
    static String feignClientJava(String pkg, String stem, String serviceName, String entity) {
        return """
                package %s;

                import com.codegen.common.result.Result;
                import org.springframework.cloud.openfeign.FeignClient;
                import org.springframework.web.bind.annotation.GetMapping;
                import org.springframework.web.bind.annotation.PostMapping;
                import org.springframework.web.bind.annotation.RequestBody;
                import org.springframework.web.bind.annotation.RequestParam;

                /**
                 * %s-%s 服务 Feign 客户端（V9.31 全栈打通）。
                 * 坑库：必须显式声明 fallback 与 configuration = FeignTimeoutConfig.class，
                 * 裸 Feign 无超时配置会导致下游抖动时调用线程挂起并级联雪崩。
                 */
                @FeignClient(name = "%s-%s", path = "/api/%s",
                        fallback = %sClientFallback.class,
                        configuration = FeignTimeoutConfig.class)
                public interface %sClient {

                    @GetMapping("/{id}")
                    Result<%sDTO> getById(@RequestParam("id") Long id);

                    @PostMapping("/save")
                    Result<Long> save(@RequestBody %sDTO dto);
                }
                """.formatted(
                        pkg,
                        stem, serviceName,
                        stem, serviceName, serviceName,
                        entity,
                        entity,
                        entity,
                        entity);
    }

    /** Feign 熔断降级实现：implements 客户端接口，返回 Result.fail 中文降级提示。 */
    static String feignFallbackJava(String pkg, String stem, String serviceName, String entity) {
        return """
                package %s;

                import com.codegen.common.result.Result;
                import org.springframework.stereotype.Component;

                /**
                 * %s-%s 服务熔断降级实现（V9.31）。
                 * 中文降级提示：下游不可用时返回友好提示，不向前端暴露内部异常堆栈。
                 */
                @Component
                public class %sClientFallback implements %sClient {

                    @Override
                    public Result<%sDTO> getById(Long id) {
                        return Result.fail(503, "%s 服务暂时不可用，查询%s已降级，请稍后重试");
                    }

                    @Override
                    public Result<Long> save(%sDTO dto) {
                        return Result.fail(503, "%s 服务暂时不可用，保存%s已降级，请稍后重试");
                    }
                }
                """.formatted(
                        pkg,
                        stem, serviceName,
                        entity, entity,
                        entity,
                        serviceName, entity,
                        entity,
                        serviceName, entity);
    }

    /** Feign 全局超时与指数退避重试配置：connectTimeout=3000、readTimeout=10000、最多重试 3 次。 */
    static String feignTimeoutConfigJava(String pkg) {
        return """
                package %s;

                import feign.Request;
                import feign.Retryer;
                import org.springframework.context.annotation.Bean;
                import org.springframework.context.annotation.Configuration;

                /**
                 * Feign 超时与重试配置（V9.31）。
                 * 坑库：裸 Feign 无超时会级联雪崩——下游响应慢时调用方线程被长期占用，
                 * 线程池打满后沿调用链向上传导，最终整条链路不可用。务必设置合理超时 + 有限重试。
                 */
                @Configuration
                public class FeignTimeoutConfig {

                    @Bean
                    public Request.Options requestOptions() {
                        // connectTimeout=3000ms，readTimeout=10000ms
                        return new Request.Options(3000, 10000);
                    }

                    @Bean
                    public Retryer retryer() {
                        // 指数退避：初始 100ms，上限 1000ms，最多重试 3 次（含首次共 4 次尝试）
                        return new Retryer.Default(100, 1000, 3);
                    }
                }
                """.formatted(pkg);
    }

    /** 网关鉴权过滤器：解析 Bearer token 的 payload 取 user_id，下发 X-User-Id；排除登录白名单。 */
    static String gatewayAuthFilterJava(String pkg) {
        return """
                package %s;

                import org.springframework.cloud.gateway.filter.GatewayFilterChain;
                import org.springframework.cloud.gateway.filter.GlobalFilter;
                import org.springframework.core.Ordered;
                import org.springframework.http.HttpHeaders;
                import org.springframework.http.server.reactive.ServerHttpRequest;
                import org.springframework.stereotype.Component;
                import org.springframework.web.server.ServerWebExchange;
                import reactor.core.publisher.Mono;

                import java.nio.charset.StandardCharsets;
                import java.util.Base64;
                import java.util.Set;

                /**
                 * 网关鉴权过滤器（V9.31）：从 Authorization: Bearer <token> 的 payload 解析 user_id，
                 * 以 X-User-Id Header 下发给下游服务，下游 UserContext 直接读取该 Header。
                 * 注意：本示例只做 payload 解析，不校验签名；
                 * 生产环境必须接入 JWT 校验（验签、过期时间、issuer），否则 token 可被伪造。
                 */
                @Component
                public class GatewayAuthFilter implements GlobalFilter, Ordered {

                    private static final Set<String> WHITE_LIST = Set.of("/auth/login");

                    @Override
                    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
                        String path = exchange.getRequest().getPath().value();
                        if (WHITE_LIST.contains(path)) {
                            return chain.filter(exchange);
                        }
                        String auth = exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
                        if (auth != null && auth.startsWith("Bearer ")) {
                            String userId = parseUserId(auth.substring(7));
                            if (userId != null && !userId.isBlank()) {
                                ServerHttpRequest mutated = exchange.getRequest().mutate()
                                        .header("X-User-Id", userId)
                                        .build();
                                return chain.filter(exchange.mutate().request(mutated).build());
                            }
                        }
                        return chain.filter(exchange);
                    }

                    /**
                     * 从 JWT payload（第二段）base64url 解码后提取 user_id；生产务必先验签再取 Claims。
                     */
                    private String parseUserId(String token) {
                        try {
                            String[] parts = token.split("\\\\.");
                            if (parts.length < 2) {
                                return null;
                            }
                            String payload = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8);
                            String key = "\\"user_id\\"";
                            int idx = payload.indexOf(key);
                            if (idx < 0) {
                                return null;
                            }
                            String rest = payload.substring(idx + key.length());
                            int colon = rest.indexOf(':');
                            if (colon < 0) {
                                return null;
                            }
                            String value = rest.substring(colon + 1).trim();
                            return value.startsWith("\\"") ? value.substring(1, value.indexOf('"', 1))
                                    : value.split("[,}][ ]*")[0];
                        } catch (Exception e) {
                            return null;
                        }
                    }

                    @Override
                    public int getOrder() {
                        return Ordered.HIGHEST_PRECEDENCE;
                    }
                }
                """.formatted(pkg);
    }

    /** 下游 UserContext 覆盖版：ThreadLocal + 请求头 X-User-Id，禁止绕网关直连（Header 可伪造）。 */
    static String userContextHeaderJava(String pkg) {
        return """
                package %s;

                import jakarta.servlet.http.HttpServletRequest;
                import org.springframework.web.context.request.RequestContextHolder;
                import org.springframework.web.context.request.ServletRequestAttributes;

                /**
                 * 下游用户上下文工具类（V9.31 覆盖版，V9.7 UserContext 增强）。
                 * 优先读 ThreadLocal（供异步线程/内部调用显式设置），其次从请求头 X-User-Id 读取。
                 * 坑库：禁止绕过网关直连本服务，否则攻击者可伪造 X-User-Id 冒充任意用户；
                 * 生产环境必须配合内网隔离 / mTLS，只信任来自网关的流量。
                 */
                public final class UserContext {

                    private static final ThreadLocal<String> USER_ID = new ThreadLocal<>();

                    private UserContext() {
                    }

                    public static String getUserId() {
                        String local = USER_ID.get();
                        if (local != null && !local.isBlank()) {
                            return local;
                        }
                        ServletRequestAttributes attrs =
                                (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
                        if (attrs != null) {
                            HttpServletRequest request = attrs.getRequest();
                            String header = request.getHeader("X-User-Id");
                            if (header != null && !header.isBlank()) {
                                return header;
                            }
                        }
                        return null;
                    }

                    public static void set(String userId) {
                        USER_ID.set(userId);
                    }

                    public static void clear() {
                        USER_ID.remove();
                    }
                }
                """.formatted(pkg);
    }

    /** Feign 调用鉴权透传拦截器：从当前 RequestContextHolder 读 X-User-Id 并自动带到下游。 */
    static String feignAuthInterceptorJava(String pkg) {
        return """
                package %s;

                import feign.RequestInterceptor;
                import feign.RequestTemplate;
                import jakarta.servlet.http.HttpServletRequest;
                import org.springframework.stereotype.Component;
                import org.springframework.web.context.request.RequestContextHolder;
                import org.springframework.web.context.request.ServletRequestAttributes;

                /**
                 * Feign 鉴权透传拦截器（V9.31）：自动把当前请求的 X-User-Id Header 透传到下游，
                 * 保证「网关 -> A 服务 -> B 服务」多级调用链上用户身份不丢失。
                 */
                @Component
                public class FeignAuthInterceptor implements RequestInterceptor {

                    @Override
                    public void apply(RequestTemplate template) {
                        ServletRequestAttributes attrs =
                                (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
                        if (attrs == null) {
                            return;
                        }
                        HttpServletRequest request = attrs.getRequest();
                        String userId = request.getHeader("X-User-Id");
                        if (userId != null && !userId.isBlank()) {
                            template.header("X-User-Id", userId);
                        }
                    }
                }
                """.formatted(pkg);
    }

    /** Resilience4j 容错配置片段：Feign 超时 + 熔断 + 舱壁 + 时间限制（合并到 application.yml）。 */
    static String resilienceYml(String stem) {
        return """
                # V9.31 %s 微服务 Resilience4j 容错配置片段（合并到 application.yml）
                feign:
                  client:
                    config:
                      default:
                        # 连接超时 3000ms / 读取超时 10000ms，避免裸 Feign 无超时级联雪崩
                        connectTimeout: 3000
                        readTimeout: 10000

                resilience4j:
                  circuitbreaker:
                    instances:
                      %sService:
                        # 滑动窗口大小 20
                        slidingWindowSize: 20
                        # 失败率阈值 50，达到即熔断
                        failureRateThreshold: 50
                        # 最小调用次数 10，低于此数不熔断
                        minimumNumberOfCalls: 10
                        # 熔断打开后等待 10s 进入半开
                        waitDurationInOpenState: 10s
                  bulkhead:
                    instances:
                      %sService:
                        # 最大并发调用 25，防止线程池被打满
                        maxConcurrentCalls: 25
                  timelimit:
                    instances:
                      %sService:
                        # 单次调用超时 8s
                        timeoutDuration: 8s
                """.formatted(stem, stem, stem, stem);
    }
}
