package com.codegen.service.impl;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** V9.31 可观测性产物工厂单测：只校验生成内容关键字，不启动 Spring 上下文。 */
class ScaffoldObservabilityWriterTest {

    @Test
    @DisplayName("追踪配置包含 ObservationRegistry、traceparent 与 w3c")
    void 追踪配置包含可观测核心要素() {
        String out = ScaffoldObservabilityWriter.tracingConfigJava("com.example.config");
        assertTrue(out.contains("ObservationRegistry"), "应注册 ObservationRegistry");
        assertTrue(out.contains("traceparent"), "应说明 W3C traceparent 传播");
        assertTrue(out.contains("w3c"), "应指示 yaml 使用 w3c 传播");
    }

    @Test
    @DisplayName("任务装饰器包含 TaskDecorator、MDC 与清理逻辑")
    void 任务装饰器包含上下文透传与清理() {
        String out = ScaffoldObservabilityWriter.taskDecoratorJava("com.example.config");
        assertTrue(out.contains("TaskDecorator"), "应生成 TaskDecorator bean");
        assertTrue(out.contains("MDC"), "应复制 MDC 上下文");
        assertTrue(out.contains("clear") || out.contains("finally"), "应在 finally 中清理上下文");
    }

    @Test
    @DisplayName("Feign 拦截器包含 RequestInterceptor 与 traceparent")
    void Feign拦截器透传W3CTrace头() {
        String out = ScaffoldObservabilityWriter.feignTraceInterceptorJava("com.example.feign");
        assertTrue(out.contains("RequestInterceptor"), "应实现 Feign RequestInterceptor");
        assertTrue(out.contains("traceparent"), "应写入 W3C traceparent 头");
    }

    @Test
    @DisplayName("MQ 工具包含 Message/Header 与 traceparent")
    void MQ工具透传Trace头() {
        String out = ScaffoldObservabilityWriter.mqTraceSupportJava("com.example.mq");
        assertTrue(out.contains("Message") || out.contains("Header"), "应操作 Message Header");
        assertTrue(out.contains("traceparent"), "应使用 traceparent 传递 Trace");
    }

    @Test
    @DisplayName("可观测 YAML 包含 w3c 与 management.tracing")
    void 配置片段包含W3C传播与追踪配置() {
        String out = ScaffoldObservabilityWriter.observationYml("demo");
        assertTrue(out.contains("w3c"), "传播类型应为 w3c");
        assertTrue(out.contains("management.tracing"), "应包含 management.tracing 配置");
    }

    @Test
    @DisplayName("跨模块测试包含 SpringBootTest、MockMvc 与 H2")
    void 跨模块测试包含启动测试与内存库() {
        String out = ScaffoldObservabilityWriter.crossModuleTestJava(
                "com.example.bootstrap", "demo", "Demo", "user");
        assertTrue(out.contains("@SpringBootTest"), "应使用 @SpringBootTest");
        assertTrue(out.contains("MockMvc"), "应使用 MockMvc 测列表接口");
        assertTrue(out.contains("H2") || out.contains("h2"), "应配置 H2 内存库");
    }

    @Test
    @DisplayName("测试依赖片段包含 spring-boot-starter-test 与 h2")
    void 测试依赖片段包含测试启动器与H2() {
        String out = ScaffoldObservabilityWriter.testPomFragment();
        assertTrue(out.contains("spring-boot-starter-test"), "应包含测试启动器");
        assertTrue(out.contains("h2"), "应包含 H2 依赖");
    }
}
