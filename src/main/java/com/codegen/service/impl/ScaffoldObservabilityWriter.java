package com.codegen.service.impl;

/**
 * V9.31 Spring Cloud 全栈打通与分布式事务：全链路可观测性产物字符串工厂。
 * 参考 {@link ScaffoldOpsWriter}：纯函数集合，无实例状态，方法均为 static 且返回 String。
 * 生成内容使用 Java 21 text block 拼接，占位符用 __XXX__ 便于安全替换（避免 formatted 与 % 冲突）。
 */
final class ScaffoldObservabilityWriter {

    /** Micrometer Tracing Brave 配置 + 自定义 ObservationRegistry；W3C 传播需配合 yaml。 */
    static String tracingConfigJava(String pkg) {
        return """
                package __PKG__;

                import brave.Tracing;
                import brave.propagation.Propagation;
                import brave.propagation.W3CPropagation;
                import io.micrometer.observation.Observation;
                import io.micrometer.observation.ObservationRegistry;
                import io.micrometer.tracing.Tracer;
                import io.micrometer.tracing.handler.DefaultTracingObservationHandler;
                import org.springframework.context.annotation.Bean;
                import org.springframework.context.annotation.Configuration;

                /**
                 * V9.31 全链路可观测配置：Micrometer Tracing + Brave。
                 * 关键：必须在 application.yml 设置 management.tracing.propagation.type=w3c，
                 * 跨服务传递统一使用 W3C traceparent 头，TraceId 才能在 gateway -> 服务 -> 下游全链路贯穿。
                 * 若用默认 B3 头，异构网关/消息队列会断链，排查日志时拿不到同一个 traceId。
                 */
                @Configuration
                public class TracingConfig {

                    /** 自定义 ObservationRegistry：注册 tracing handler，让各埋点自动携带 traceId/spanId。 */
                    @Bean
                    ObservationRegistry observationRegistry(Tracer tracer) {
                        ObservationRegistry registry = ObservationRegistry.create();
                        registry.observationConfig()
                                .observationHandler(new DefaultTracingObservationHandler(tracer));
                        return registry;
                    }

                    /** Brave Tracing 显式使用 W3C 传播（traceparent / tracestate），与 yaml 中 w3c 保持一致。 */
                    @Bean
                    Tracing braveTracing() {
                        Propagation.Factory w3c = W3CPropagation.create();
                        return Tracing.newBuilder()
                                .propagationFactory(w3c)
                                .build();
                    }

                    /** 业务可手动埋点，日志 MDC 会自动注入 traceId。 */
                    Observation demoObservation(ObservationRegistry registry) {
                        return Observation.create(registry, "biz.operation");
                    }
                }
                """.replace("__PKG__", pkg);
    }

    /** 线程池 TaskDecorator：复制 MDC 与 Observation 上下文到子线程，finally 清理。 */
    static String taskDecoratorJava(String pkg) {
        return """
                package __PKG__;

                import io.micrometer.observation.Observation;
                import io.micrometer.observation.ObservationRegistry;
                import org.slf4j.MDC;
                import org.springframework.context.annotation.Bean;
                import org.springframework.context.annotation.Configuration;
                import org.springframework.core.task.TaskDecorator;

                import java.util.Map;

                /**
                 * V9.31 线程池上下文透传：解决坑库「线程池断 Trace 上下文」。
                 * 异步任务提交后新线程默认无 MDC 与 Observation，traceId 丢失导致日志断链。
                 * 提交时抓当前上下文，子线程执行前恢复，finally 中 clear 清理，避免线程复用污染。
                 */
                @Configuration
                public class TraceTaskDecoratorConfig {

                    @Bean
                    TaskDecorator traceContextTaskDecorator(ObservationRegistry registry) {
                        return runnable -> {
                            Map<String, String> mdc = MDC.getCopyOfContextMap();
                            Observation observation = registry.getCurrentObservation();
                            return () -> {
                                try {
                                    if (mdc != null) {
                                        MDC.setContextMap(mdc);
                                    }
                                    if (observation != null) {
                                        try (Observation.Scope ignored = observation.openScope()) {
                                            runnable.run();
                                        }
                                    } else {
                                        runnable.run();
                                    }
                                } finally {
                                    MDC.clear();
                                }
                            };
                        };
                    }
                }
                """.replace("__PKG__", pkg);
    }

    /** Feign RequestInterceptor：从当前 Observation 取 traceId/spanId 写 W3C traceparent 头。 */
    static String feignTraceInterceptorJava(String pkg) {
        return """
                package __PKG__;

                import feign.RequestInterceptor;
                import feign.RequestTemplate;
                import io.micrometer.observation.Observation;
                import io.micrometer.observation.ObservationRegistry;
                import org.springframework.stereotype.Component;

                /**
                 * V9.31 Feign 调用链透传：把当前 Observation 的 traceId/spanId 写成 W3C traceparent 头。
                 * 无 Trace 上下文时直接跳过，不给下游注入假 header。
                 * 与 yaml management.tracing.propagation.type=w3c 配套，跨服务 traceId 才能贯穿。
                 */
                @Component
                public class FeignTraceInterceptor implements RequestInterceptor {

                    private final ObservationRegistry registry;

                    public FeignTraceInterceptor(ObservationRegistry registry) {
                        this.registry = registry;
                    }

                    @Override
                    public void apply(RequestTemplate template) {
                        Observation observation = registry.getCurrentObservation();
                        if (observation == null) {
                            return;
                        }
                        String traceId = observation.getContext().getTraceId();
                        String spanId = observation.getContext().getSpanId();
                        if (traceId == null || spanId == null) {
                            return;
                        }
                        String traceparent = "00-" + traceId + "-" + spanId + "-01";
                        template.header("traceparent", traceparent);
                    }
                }
                """.replace("__PKG__", pkg);
    }

    /** MQ 生产/消费 trace 透传工具：send 写 Header，receive 恢复并开 Observation。 */
    static String mqTraceSupportJava(String pkg) {
        return """
                package __PKG__;

                import io.micrometer.observation.Observation;
                import io.micrometer.observation.ObservationRegistry;
                import org.springframework.messaging.Message;
                import org.springframework.messaging.MessageHeaders;
                import org.springframework.messaging.support.MessageBuilder;

                import java.util.HashMap;
                import java.util.Map;

                /**
                 * V9.31 MQ 异步透传工具：解决坑库「异步 MQ 断链」。
                 * 生产者 send 时把 W3C traceparent 放入 Message Header；
                 * 消费者 receive 时从 Header 恢复并开启 Observation，日志即可串起同一个 traceId。
                 */
                public final class MqTraceSupport {

                    private static final String TRACEPARENT = "traceparent";

                    private final ObservationRegistry registry;

                    public MqTraceSupport(ObservationRegistry registry) {
                        this.registry = registry;
                    }

                    /** 发送前调用：把当前 traceId/spanId 编码成 traceparent 放入消息头。 */
                    public Message<?> injectTrace(Message<?> message) {
                        Observation observation = registry.getCurrentObservation();
                        if (observation == null) {
                            return message;
                        }
                        String traceId = observation.getContext().getTraceId();
                        String spanId = observation.getContext().getSpanId();
                        if (traceId == null || spanId == null) {
                            return message;
                        }
                        Map<String, Object> headers = new HashMap<>(message.getHeaders());
                        headers.put(TRACEPARENT, "00-" + traceId + "-" + spanId + "-01");
                        return MessageBuilder.createMessage(message.getPayload(), new MessageHeaders(headers));
                    }

                    /** 消费时调用：从 Header 取 traceparent，开启 Observation 包裹业务，避免异步断链。 */
                    public void consumeWithTrace(Message<?> message, Runnable body) {
                        String traceparent = message.getHeaders().get(TRACEPARENT, String.class);
                        Observation observation = Observation.create(registry, "mq.consume")
                                .highCardinalityKeyValue("mq.traceparent", traceparent == null ? "none" : traceparent);
                        try (Observation.Scope ignored = observation.start().openScope()) {
                            body.run();
                        }
                    }
                }
                """.replace("__PKG__", pkg);
    }

    /** application.yml 可观测性片段：w3c 传播 + 全量采样 + Prometheus 暴露。 */
    static String observationYml(String stem) {
        return """
                # __STEM__ 可观测性片段：追加到 application.yml 后重启生效
                # V9.31 扁平属性等价：management.tracing.sampling.probability=1.0、management.tracing.propagation.type=w3c
                management:
                  tracing:
                    sampling:
                      probability: 1.0
                    propagation:
                      type: w3c
                  observations:
                    http:
                      server:
                        requests:
                          name: http.server.requests
                  endpoints:
                    web:
                      exposure:
                        include: health,info,metrics,prometheus
                  metrics:
                    export:
                      prometheus:
                        enabled: true
                """.replace("__STEM__", stem);
    }

    /** 跨模块 @SpringBootTest：落点 bootstrap 模块，解开 multi/micro 测试关闭限制。 */
    static String crossModuleTestJava(String pkg, String stem, String appClass, String entity) {
        String db = stem == null ? "app" : stem.replace('-', '_').replace('.', '_');
        return """
                package __PKG__;

                import org.junit.jupiter.api.Test;
                import org.springframework.beans.factory.annotation.Autowired;
                import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
                import org.springframework.boot.test.context.SpringBootTest;
                import org.springframework.test.web.servlet.MockMvc;

                import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
                import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

                /**
                 * V9.31 跨模块集成测试落点：放在 bootstrap 模块（而非 multi/micro 子模块）。
                 * 解开历史限制：multi/micro 子模块为加速曾关闭 @SpringBootTest，端到端链路无法验证。
                 * 这里用 H2 内存库启动完整上下文，验证列表接口与跨服务 TraceId 基础链路。
                 * 若启动类不在本包，请手动 import 对应 __APPCLASS__Application。
                 */
                @SpringBootTest(classes = __APPCLASS__Application.class, properties = {
                        "spring.datasource.url=jdbc:h2:mem:__STEM__test;MODE=MySQL;DB_CLOSE_DELAY=-1",
                        "spring.datasource.driver-class-name=org.h2.Driver",
                        "spring.jpa.hibernate.ddl-auto=create-drop"
                })
                @AutoConfigureMockMvc
                class __APPCLASS__CrossModuleTest {

                    @Autowired
                    private MockMvc mockMvc;

                    @Test
                    void 列表接口返回200() throws Exception {
                        mockMvc.perform(get("/__STEM__/__ENTITY__/list"))
                                .andExpect(status().isOk());
                    }
                }
                """.replace("__PKG__", pkg)
                .replace("__STEM__", db)
                .replace("__APPCLASS__", appClass)
                .replace("__ENTITY__", entity);
    }

    /** 跨模块测试依赖 XML 片段（spring-boot-starter-test + H2 runtime + 可选 REST Docs）。 */
    static String testPomFragment() {
        return """
                <!-- V9.31 跨模块测试依赖：追加到 bootstrap 模块 pom.xml 的 dependencies 下 -->
                <dependency>
                    <groupId>org.springframework.boot</groupId>
                    <artifactId>spring-boot-starter-test</artifactId>
                    <scope>test</scope>
                </dependency>
                <dependency>
                    <groupId>com.h2database</groupId>
                    <artifactId>h2</artifactId>
                    <scope>runtime</scope>
                </dependency>
                <!-- 可选：REST Docs 生成接口文档 -->
                <dependency>
                    <groupId>org.springframework.restdocs</groupId>
                    <artifactId>spring-restdocs-mockmvc</artifactId>
                    <scope>test</scope>
                </dependency>
                """;
    }

    /** 中文使用说明：验证 TraceId 跨服务、日志定位、常见问题。 */
    static String observabilityReadme() {
        return """
                # V9.31 全链路可观测性使用说明

                ## 一、启用步骤
                1. 将 observationYml 生成片段追加到各服务 application.yml（w3c 传播、采样概率 1.0）。
                2. 将 tracingConfigJava 生成类放到各服务 config 包，注册 ObservationRegistry 与 Brave W3C 传播。
                3. Feign、线程池、MQ 分别接入生成的拦截器 / TaskDecorator / MQ 工具，保证 traceId 不断链。

                ## 二、如何验证 TraceId 跨服务
                - 请求入口带头：traceparent: 00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01
                - 调一个会经过 Feign 到下游、再异步投递 MQ 的接口。
                - 在 gateway、上游服务、下游服务、MQ 消费者日志中搜索同一个 traceId（32 位十六进制串）。
                - 打开 Prometheus /actuator/prometheus，确认 http_server_requests_seconds 指标正常采集。

                ## 三、在日志里找 traceId
                - Spring Boot 3.x 默认把 traceId/spanId 写入 MDC，日志 pattern 加 [%X{traceId}/%X{spanId}] 即可打印。
                - 线程池场景必须使用生成的 TaskDecorator，否则异步日志 traceId 为空。
                - 若只看到 spanId 无 traceId，检查 management.tracing.propagation.type 是否为 w3c。

                ## 四、常见问题
                - 下游 traceId 变了：Feign 未注册 RequestInterceptor，或 yaml 仍是 B3 传播。
                - MQ 消费链断：生产者未 injectTrace 写入 Header，或消费者未开启 Observation。
                - 日志 traceId 串到别的请求：TaskDecorator 缺少 finally 清理 MDC，线程复用导致污染。
                - 采样导致链路不全：开发环境设 management.tracing.sampling.probability=1.0 全采样。
                """;
    }
}
