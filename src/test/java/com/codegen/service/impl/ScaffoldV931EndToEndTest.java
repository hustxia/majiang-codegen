package com.codegen.service.impl;

import com.codegen.config.GenOutputProperties;
import com.codegen.dto.GenScaffoldDTO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * V9.31 端到端契约：真实调用 scaffold 生成 micro 工程，钉死两条线——
 * ① cloudOn+txOn 时 V9.31 产物文件齐全；② 全部关闭时不产生任何 V9.31 文件（零 diff）。
 *
 * <p>不连数据库、不启 Spring：用反射注入 outputProperties（projectId 留空绕开 i18n 查询）。
 */
class ScaffoldV931EndToEndTest {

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

    private GenScaffoldDTO dto(String suffix, boolean cloud, boolean tx) {
        GenScaffoldDTO d = new GenScaffoldDTO();
        d.setProjectName("v931demo");
        d.setRootPackage("com.v931demo");
        d.setProjectStructure("micro");
        d.setBackendModule("server" + suffix);
        d.setFrontendModule("web" + suffix);
        d.setCloudEnabled(cloud);
        d.setTxEnabled(tx);
        d.setTestEnabled(true);
        d.setWithFrontend(false); // 只验后端产物
        d.setServerPort(8080);
        return d;
    }

    @Test
    @DisplayName("cloudOn+txOn：V9.31 全家桶+事务产物文件齐全")
    void 开启时产物齐全() throws Exception {
        Path tmp = Files.createTempDirectory("v931-on-");
        Path backend = tmp.resolve("backend");
        Path frontend = tmp.resolve("frontend");
        service(backend, frontend).scaffold(dto("on", true, true));
        backend = backend.resolve("serveron"); // resolveRoot 会拼 backendModule

        String pkg = "com/v931demo";
        // M1 网关/Nacos
        assertTrue(Files.exists(backend.resolve("v931demo-gateway/src/main/java/" + pkg + "/gateway/AuthHeaderGlobalFilter.java")));
        assertTrue(Files.exists(backend.resolve("v931demo-bootstrap/src/main/resources/bootstrap.yml")));
        // M2 Feign/鉴权
        assertTrue(Files.exists(backend.resolve("v931demo-service/src/main/java/" + pkg + "/remote/SampleClient.java")));
        assertTrue(Files.exists(backend.resolve("v931demo-service/src/main/java/" + pkg + "/config/FeignTimeoutConfig.java")));
        assertTrue(Files.exists(backend.resolve("v931demo-common/src/main/java/" + pkg + "/common/context/GatewayUserContext.java")));
        // M4 可观测
        assertTrue(Files.exists(backend.resolve("v931demo-service/src/main/java/" + pkg + "/config/TracingConfig.java")));
        assertTrue(Files.exists(backend.resolve("v931demo-service/src/main/java/" + pkg + "/config/TraceTaskDecorator.java")));
        // M3 事务
        assertTrue(Files.exists(backend.resolve("v931demo-bootstrap/src/main/java/" + pkg + "/tx/TxIdContext.java")));
        assertTrue(Files.exists(backend.resolve("v931demo-bootstrap/src/main/resources/db/tx-branch-status.sql")));
        // 生成的 pom 带关键依赖
        String parentPom = Files.readString(backend.resolve("pom.xml"));
        assertTrue(parentPom.contains("seata.version") && parentPom.contains("resilience4j.version"));
        String servicePom = Files.readString(backend.resolve("v931demo-service/pom.xml"));
        assertTrue(servicePom.contains("micrometer-tracing-bridge-brave"));
        assertTrue(servicePom.contains("resilience4j-spring-boot3"));
    }

    @Test
    @DisplayName("全关：不产生任何 V9.31 文件（零 diff 契约）")
    void 关闭时零diff() throws Exception {
        Path tmp = Files.createTempDirectory("v931-off-");
        Path backend = tmp.resolve("backend");
        Path frontend = tmp.resolve("frontend");
        service(backend, frontend).scaffold(dto("off", false, false));
        backend = backend.resolve("serveroff"); // resolveRoot 会拼 backendModule

        String pkg = "com/v931demo";
        assertFalse(Files.exists(backend.resolve("v931demo-gateway/src/main/java/" + pkg + "/gateway/AuthHeaderGlobalFilter.java")));
        assertFalse(Files.exists(backend.resolve("v931demo-service/src/main/java/" + pkg + "/remote/SampleClient.java")));
        assertFalse(Files.exists(backend.resolve("v931demo-service/src/main/java/" + pkg + "/config/TracingConfig.java")));
        assertFalse(Files.exists(backend.resolve("v931demo-bootstrap/src/main/java/" + pkg + "/tx/TxIdContext.java")));
        assertFalse(Files.exists(backend.resolve("v931demo-bootstrap/src/main/resources/db/tx-branch-status.sql")));
        String parentPom = Files.readString(backend.resolve("pom.xml"));
        assertFalse(parentPom.contains("seata.version") && parentPom.contains("resilience4j.version"));
    }
}
