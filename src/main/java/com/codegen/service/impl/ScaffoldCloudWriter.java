package com.codegen.service.impl;

import java.util.List;

/**
 * V9.31 Spring Cloud 全栈打通与分布式事务：云原生产物字符串工厂。
 * 与 {@link ScaffoldOpsWriter} 同款——包级可见 final class、纯静态 String 工厂、无实例状态。
 */
final class ScaffoldCloudWriter {

    /**
     * 网关 application.yml：server.port = 业务端口+1，Nacos discovery 注册 + gateway locator。
     * 路由红线：每个服务只生成一条逗号分隔的 Path 断言，多条 Path 是取交集关系会恒 404。
     */
    static String gatewayApplicationYml(String pkg, String stem, String serverPortRaw, List<String> serviceNames) {
        int gatewayPort = parsePort(serverPortRaw) + 1;
        List<String> names = (serviceNames == null || serviceNames.isEmpty()) ? List.of("demo") : serviceNames;

        StringBuilder routes = new StringBuilder();
        for (String svc : names) {
            routes.append("""
                    - id: %s
                      uri: lb://%s-%s
                      predicates:
                        - Path=/api/%s/**,/%s/**
                    """.formatted(svc, stem, svc, svc, svc));
        }

        return """
                # V9.31 网关 application.yml（代码生成器产出）
                # 根包名：%s
                # server.port = 业务端口+1：业务端口 %s，网关端口 %d
                # 容器 JVM 建议 -Xms256m -Xmx512m（默认堆过大易被内存限制 OOMKill）
                # 路由红线：一个服务只写一条 Path 断言，多个路径用逗号分隔；多条 Path 是取交集关系会恒 404
                server:
                  port: %d
                spring:
                  application:
                    name: %s-gateway
                  cloud:
                    nacos:
                      discovery:
                        server-addr: ${NACOS_ADDR:127.0.0.1:8848}
                    gateway:
                      discovery:
                        locator:
                          enabled: true
                          lower-case-service-id: true
                      routes:
                """.formatted(pkg, serverPortRaw, gatewayPort, gatewayPort, stem)
                + routes;
    }

    /**
     * Nacos Config 契约：namespace/group/dataId 命名约定 + server-addr 环境变量 + spring.config.import。
     * Boot 3 默认不读 bootstrap.yml，以 application.yml 为准。
     */
    static String nacosConfigYml(String stem, String namespace, String group) {
        return """
                # V9.31 Nacos Config 契约
                # 注意：Spring Boot 3 默认不读 bootstrap.yml（需 spring-cloud-starter-bootstrap 才加载）；
                #       以 application.yml 为准，用 spring.config.import 导入（等价扁平键：spring.config.import=optional:nacos:...）。
                spring:
                  application:
                    name: %s-server
                  config:
                    import: optional:nacos:%s-server.yml
                  cloud:
                    nacos:
                      config:
                        server-addr: ${NACOS_ADDR:127.0.0.1:8848}
                        namespace: %s
                        group: %s
                        file-extension: yaml
                        # dataId 命名约定：{stem}-{service}.yml，例如 %s-order.yml
                """.formatted(stem, stem, namespace, group, stem);
    }

    /**
     * docker-compose.yml：Nacos standalone + 各业务服务 + gateway；seataEnabled 控制 Seata 服务端容器。
     * 所有服务 depends_on nacos 并加 healthcheck，暴露端口按业务端口递增。
     */
    static String dockerComposeCloud(String project, String stem, String serverPortRaw,
                                     boolean seataEnabled, List<String> serviceNames) {
        int basePort = parsePort(serverPortRaw);
        int gatewayPort = basePort + 1;
        List<String> names = (serviceNames == null || serviceNames.isEmpty()) ? List.of("demo") : serviceNames;

        StringBuilder sb = new StringBuilder();
        sb.append("""
                # V9.31 云原生一键编排：Nacos + 业务服务 + 网关（project=%s）
                # 一键起命令：docker compose up -d && docker compose ps && docker compose logs -f gateway
                # JVM 堆：-Xms256m -Xmx512m，避免容器内存超限被 OOMKill
                services:
                  nacos:
                    image: nacos/nacos-server:v2.3.2
                    container_name: %s-nacos
                    environment:
                      MODE: standalone
                      JAVA_OPT: "-Xms256m -Xmx512m"
                    ports:
                      - "8848:8848"
                    healthcheck:
                      test: ["CMD", "curl", "-f", "http://localhost:8848/nacos/v1/console/health/readiness"]
                      interval: 10s
                      retries: 30
                """.formatted(project, stem));

        for (int i = 0; i < names.size(); i++) {
            String svc = names.get(i);
            int port = basePort + 2 + i;
            sb.append("""
                      %s-%s:
                        image: %s-%s:latest
                        container_name: %s-%s
                        ports:
                          - "%d:%d"
                        environment:
                          SERVER_PORT: "%d"
                          SPRING_CLOUD_NACOS_DISCOVERY_SERVER_ADDR: nacos:8848
                        depends_on:
                          nacos:
                            condition: service_healthy
                        healthcheck:
                          test: ["CMD", "curl", "-f", "http://localhost:%d/actuator/health"]
                          interval: 10s
                          retries: 30
                    """.formatted(stem, svc, stem, svc, stem, svc, port, port, port, port));
        }

        sb.append("""
                  gateway:
                    image: %s-gateway:latest
                    container_name: %s-gateway
                    ports:
                      - "%d:%d"
                    environment:
                      SERVER_PORT: "%d"
                      SPRING_CLOUD_NACOS_DISCOVERY_SERVER_ADDR: nacos:8848
                    depends_on:
                      nacos:
                        condition: service_healthy
                """.formatted(stem, stem, gatewayPort, gatewayPort, gatewayPort));

        if (seataEnabled) {
            sb.append("""
                      seata-server:
                        image: seataio/seata-server:2.0.0
                        container_name: %s-seata
                        ports:
                          - "8091:8091"
                        environment:
                          SEATA_PORT: 8091
                        depends_on:
                          nacos:
                            condition: service_healthy
                    """.formatted(stem));
        } else {
            sb.append("""
                      # 可选：需要分布式事务时把 seataEnabled 设为 true，将自动生成 Seata 服务端容器（8091）
                """);
        }
        return sb.toString();
    }

    /** maven-compiler-plugin 片段：不继承 parent 缺 -parameters 会让 Feign 调用 500。 */
    static String compilerArgsFix() {
        return """
                <!-- V9.31：不继承 parent 时必须显式开启 -parameters；缺 -parameters 会让 Feign 调用 500 -->
                <plugin>
                  <groupId>org.apache.maven.plugins</groupId>
                  <artifactId>maven-compiler-plugin</artifactId>
                  <configuration>
                    <parameters>true</parameters>
                  </configuration>
                </plugin>
                """;
    }

    /** 中文说明：一键起、注册验证、路由验证 curl 示例。 */
    static String nacosReadme(String stem) {
        return """
                # %s 云原生一键启动说明（V9.31）

                ## 1. 一键起
                在生成产物根目录执行：
                  docker compose up -d
                  docker compose ps

                ## 2. 注册验证
                打开 Nacos 控制台 http://127.0.0.1:8848/nacos （默认账号 nacos/nacos），
                在「服务管理 → 服务列表」确认 %s-gateway 与各 %s-* 服务均已注册。

                ## 3. 路由验证（curl）
                  curl -i http://127.0.0.1:8081/api/order/list
                  curl -i http://127.0.0.1:8081/order/list
                两条都应被网关路由到 order 服务；若 404，检查路由是否误写成多条 Path（取交集恒 404）。
                """.formatted(stem, stem, stem);
    }

    /** 端口原始串可能带占位符，抽数字；解析失败回落 8080（仅影响演示产物端口）。 */
    private static int parsePort(String raw) {
        if (raw == null) return 8080;
        String digits = raw.replaceAll("\\D", "");
        if (digits.isEmpty()) return 8080;
        try {
            return Integer.parseInt(digits);
        } catch (NumberFormatException e) {
            return 8080;
        }
    }
}
