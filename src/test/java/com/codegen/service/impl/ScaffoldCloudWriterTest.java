package com.codegen.service.impl;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * V9.31 云原生脚手架产物基线（纯函数断言，不连库、不起 Spring）：
 * 路由单条逗号分隔 Path、Nacos Config 契约、Seata 开关、Feign -parameters 补丁。
 */
class ScaffoldCloudWriterTest {

    @Test
    void 路由断言单条逗号分隔() {
        String yml = ScaffoldCloudWriter.gatewayApplicationYml(
                "com.demo", "demo", "8080", List.of("order", "user"));

        // 统计 "Path=" 出现次数：一个服务只能有一条
        int pathCount = yml.split("Path=", -1).length - 1;
        assertEquals(2, pathCount, "两个服务应各生成一条 Path 断言");

        // 每条 Path 行必须含逗号分隔的两个路径
        List<String> pathLines = yml.lines().filter(l -> l.trim().startsWith("- Path=")).toList();
        assertEquals(2, pathLines.size(), "以 - Path= 开头的行应为 2 行");
        assertTrue(pathLines.stream().allMatch(l -> l.contains(",")), "每条 Path 行必须含逗号分隔两个路径");
        assertTrue(pathLines.stream().anyMatch(l -> l.trim().equals("- Path=/api/order/**,/order/**")),
                "order 路由必须是单条逗号分隔断言");
        assertTrue(pathLines.stream().anyMatch(l -> l.trim().equals("- Path=/api/user/**,/user/**")),
                "user 路由必须是单条逗号分隔断言");

        // 不得出现多条 Path（取交集恒 404）：不能有 ** 换行后紧跟另一个 - Path=
        assertFalse(yml.matches("(?s).*\\*\\*\\n\\s*- Path=.*"), "禁止一条路由写多条 Path（取交集恒 404）");

        // lb:// 负载均衡 uri
        assertTrue(yml.contains("lb://demo-order"), "uri 必须是 lb://demo-order");
        assertTrue(yml.contains("lb://demo-user"), "uri 必须是 lb://demo-user");
    }

    @Test
    void 网关端口为业务端口加一且空列表给默认示例() {
        String yml = ScaffoldCloudWriter.gatewayApplicationYml("com.demo", "demo", "8080", List.of());
        assertTrue(yml.contains("port: 8081"), "网关端口应为业务端口+1 = 8081");
        assertTrue(yml.contains("name: demo-gateway"), "应用名应为 stem-gateway");
        assertTrue(yml.contains("-Xms256m"), "应含 JVM 堆注释");
        assertTrue(yml.contains("- Path=/api/demo/**,/demo/**"), "空服务列表应给默认示例服务 demo");
    }

    @Test
    void Nacos配置含导入和环境变量() {
        String yml = ScaffoldCloudWriter.nacosConfigYml("demo", "public", "DEFAULT_GROUP");
        assertTrue(yml.contains("spring.config.import"), "必须含 spring.config.import");
        assertTrue(yml.contains("NACOS_ADDR"), "server-addr 必须从 NACOS_ADDR 环境变量读");
        assertTrue(yml.contains("optional:nacos:demo-server.yml"), "import 必须是 optional nacos dataId");
        assertTrue(yml.contains("namespace: public") && yml.contains("group: DEFAULT_GROUP"), "必须带 namespace/group");
        assertTrue(yml.contains("dataId 命名约定"), "必须说明 dataId 命名约定");
    }

    @Test
    void Compose按Seata开关生成容器() {
        String off = ScaffoldCloudWriter.dockerComposeCloud("hr", "demo", "8080", false, List.of("order"));
        assertFalse(off.contains("seata-server:"), "seataEnabled=false 时不得有 seata-server 容器定义");
        String on = ScaffoldCloudWriter.dockerComposeCloud("hr", "demo", "8080", true, List.of("order"));
        assertTrue(on.contains("seata-server:"), "seataEnabled=true 时必须有 seata-server 容器定义");

        assertTrue(off.contains("nacos") && off.contains("-Xms256m"), "必须含 Nacos 与 -Xms256m");
        assertTrue(off.contains("depends_on:") && off.contains("healthcheck:"), "服务必须 depends_on nacos 且加 healthcheck");
        assertTrue(off.contains("condition: service_healthy"), "depends_on 必须带健康条件");
        assertTrue(off.contains("8082:8082"), "服务端口按业务端口递增（8080+2=8082）");
        assertTrue(off.contains("8081:8081"), "网关端口为业务端口+1");
        assertTrue(off.contains("docker compose up -d"), "必须含一键起命令注释");
    }

    @Test
    void 编译器参数片段含parameters() {
        String xml = ScaffoldCloudWriter.compilerArgsFix();
        assertTrue(xml.contains("<parameters>true</parameters>"), "必须显式开启 -parameters（否则 Feign 500）");
    }
}
