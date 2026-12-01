package com.codegen.service.impl;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * V9.31 接线契约测试：固定「开关关闭零 diff / 开关开启依赖与产物齐全」两条红线。
 *
 * <p>零 diff 是能力包的硬契约：cloudOn/txOn 全关时的产物必须与 V9.30 逐字节一致，
 * 否则老用户升级生成器后重新脚手架会得到一堆没要的微服务文件。这里用 pom 与
 * gateway 配置的开关前后对比钉死这条线。
 */
class ScaffoldV931WiringTest {

    private static final String PKG = "com.demo";
    private static final String STEM = "demo";

    @Test
    @DisplayName("parent pom：开关全关与旧版逐字节一致")
    void parentPom开关全关零diff() {
        String oldWay = ScaffoldPomWriter.pomMultiParent("Demo", "demo", PKG, STEM, "demo", true, false, false);
        String newWay = ScaffoldPomWriter.pomMultiParent("Demo", "demo", PKG, STEM, "demo", true, false, false, false, false);
        assertEquals(oldWay, newWay, "cloudOn/txOn 全关时 parent pom 必须逐字节一致");
    }

    @Test
    @DisplayName("parent pom：cloudOn 带 resilience4j 版本，txOn 带 seata 版本")
    void parentPom开关开启注入版本属性() {
        String cloud = ScaffoldPomWriter.pomMultiParent("Demo", "demo", PKG, STEM, "demo", true, false, false, true, false);
        assertTrue(cloud.contains("resilience4j.version"), "cloudOn 应带 resilience4j 版本");
        assertFalse(cloud.contains("seata.version"), "cloudOn 但 txOff 不应带 seata 版本");

        String tx = ScaffoldPomWriter.pomMultiParent("Demo", "demo", PKG, STEM, "demo", true, false, false, true, true);
        assertTrue(tx.contains("seata.version"), "txOn 应带 seata 版本");
        assertTrue(tx.contains("resilience4j.version"), "txOn 蕴含 cloudOn，应带 resilience4j 版本");
    }

    @Test
    @DisplayName("网关路由：每条路由单条逗号分隔 Path，避免多 Path AND 恒 404")
    void 网关路由单条Path() {
        String yml = ScaffoldCloudWriter.gatewayApplicationYml(PKG, STEM, "8080", java.util.List.of("demo", "order"));
        // 坑库红线：同一路由下多条 Path 是 AND 关系恒 404。正确写法是每条路由只有一条 Path、多路径逗号分隔。
        // 每个 "- id:" 块内必须恰好一条 Path；断言「Path 行数 == 路由数」即证明每条路由一条。
        long routeCount = yml.lines().filter(l -> l.stripLeading().startsWith("- id:")).count();
        long pathLines = yml.lines().filter(l -> l.stripLeading().startsWith("- Path=")).count();
        assertEquals(routeCount, pathLines, "每条路由应恰好一条 Path 断言");
        assertEquals(2, routeCount, "两个服务应生成两条路由");
        // 每条 Path 行内含逗号（多路径合并到一条断言）
        assertTrue(yml.lines().anyMatch(l -> l.stripLeading().startsWith("- Path=") && l.contains(",")),
                "Path 断言应以逗号分隔多个路径");
        assertTrue(yml.contains("lb://"), "路由 uri 应走 lb:// 负载均衡");
    }

    @Test
    @DisplayName("分布式事务：自动选型四分支正确")
    void 事务自动选型() {
        assertEquals("TCC", ScaffoldTxWriter.selectStrategy("payment", false, false));
        assertEquals("LOCAL_MSG", ScaffoldTxWriter.selectStrategy("notify", false, false));
        assertEquals("SAGA", ScaffoldTxWriter.selectStrategy("order", false, true));
        assertEquals("SEATA_AT", ScaffoldTxWriter.selectStrategy("order", false, false));
    }

    @Test
    @DisplayName("幂等表 DDL：含 xid+branch_id 唯一约束（三防地基）")
    void 幂等表唯一约束() {
        String ddl = ScaffoldTxWriter.txDdlSql();
        assertTrue(ddl.contains("CREATE TABLE"), "应有建表语句");
        assertTrue(ddl.contains("xid") && ddl.contains("branch_id"), "应有 xid/branch_id 列");
        assertTrue(ddl.contains("UNIQUE") || ddl.contains("uk_xid_branch"), "应有唯一约束");
    }
}
