package com.codegen.service.impl;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** V10.10 供应链安全内核单测 */
class SupplyChainTest {

    @Test
    @DisplayName("SBOM：每个依赖一条组件、purl 规范、覆盖率100%、摘要64位可复现")
    void sbomBuild() {
        List<SbomBuilder.Dep> deps = List.of(
                new SbomBuilder.Dep("spring-boot", "3.2.0"),
                new SbomBuilder.Dep("log4j-core", "2.14.1"));
        SbomBuilder.Result r = SbomBuilder.build(deps, DependencyGate::riskOf);
        assertEquals(2, r.components().size());
        assertEquals(100, r.coveragePct());
        assertEquals("pkg:maven/spring-boot@3.2.0", r.components().get(0).purl());
        assertEquals(64, r.digest().length());
        assertTrue(r.digest().matches("[0-9a-f]+"));
        assertEquals("CRITICAL", r.components().get(1).risk());
        SbomBuilder.Result again = SbomBuilder.build(deps, DependencyGate::riskOf);
        assertEquals(r.digest(), again.digest());
    }

    @Test
    @DisplayName("SBOM 边界：空依赖拒绝")
    void emptyDepsRejected() {
        assertThrows(IllegalArgumentException.class, () -> SbomBuilder.build(List.of(), null));
    }

    @Test
    @DisplayName("漏洞门禁：CRITICAL/HIGH 强拦 BLOCK；MEDIUM 告警 WARN；无漏洞 PASS")
    void vulnGate() {
        DependencyGate.Result block = DependencyGate.scan(
                List.of(new SbomBuilder.Dep("log4j-core", "2.14.1")), null, null);
        assertEquals("BLOCK", block.verdict());
        assertEquals(1, block.vulnCritical());

        DependencyGate.Result high = DependencyGate.scan(
                List.of(new SbomBuilder.Dep("fastjson", "1.2.83")), null, null);
        assertEquals("BLOCK", high.verdict());
        assertEquals(1, high.vulnHigh());

        DependencyGate.Result warn = DependencyGate.scan(
                List.of(new SbomBuilder.Dep("commons-collections", "3.2.1")), null, null);
        assertEquals("WARN", warn.verdict());
        assertEquals(1, warn.vulnWarn());

        DependencyGate.Result pass = DependencyGate.scan(
                List.of(new SbomBuilder.Dep("spring-boot", "3.2.0")), null, null);
        assertEquals("PASS", pass.verdict());
    }

    @Test
    @DisplayName("密钥扫描：password/api_key/私钥/sk- 命中并给文件:行定位")
    void secretScan() {
        List<DependencyGate.Snippet> snippets = List.of(
                new DependencyGate.Snippet("application.yml", 12, "password= \"s3cr3t\""),
                new DependencyGate.Snippet("config.js", 5, "const api_key = \"abcdef123456\""),
                new DependencyGate.Snippet("key.pem", 1, "-----BEGIN PRIVATE KEY-----"),
                new DependencyGate.Snippet("ai.js", 9, "const k='sk-abcdefghijklmnop'"),
                new DependencyGate.Snippet("clean.java", 3, "int x = 1;"));
        DependencyGate.Result r = DependencyGate.scan(List.of(), snippets, null);
        assertEquals("BLOCK", r.verdict());
        assertEquals(4, r.secretHits());
        assertTrue(r.findings().stream().anyMatch(f -> f.location().equals("application.yml:12")));
        assertTrue(r.findings().stream().anyMatch(f -> f.location().equals("config.js:5")));
    }

    @Test
    @DisplayName("误报申诉：waivedIds 命中使发现 WAIVED，不再计入阻塞，结论降级")
    void waivedFindings() {
        List<SbomBuilder.Dep> deps = List.of(new SbomBuilder.Dep("log4j-core", "2.14.1"));
        DependencyGate.Result before = DependencyGate.scan(deps, null, null);
        assertEquals("BLOCK", before.verdict());
        String key = DependencyGate.findingKey(before.findings().get(0));
        assertTrue(key.startsWith("VULN:log4j-core:CVE-2021-44228"));
        DependencyGate.Result after = DependencyGate.scan(deps, null, Set.of(key));
        assertEquals("PASS", after.verdict());
        assertEquals("WAIVED", after.findings().get(0).status());
        assertEquals(0, after.vulnCritical());
    }

    @Test
    @DisplayName("JSON 序列化：发现明细可序列化且转义引号")
    void toJson() {
        DependencyGate.Result r = DependencyGate.scan(
                List.of(new SbomBuilder.Dep("log4j-core", "2.14.1")),
                List.of(new DependencyGate.Snippet("a\"b.yml", 1, "password=\"x\"")), null);
        String json = DependencyGate.toJson(r.findings());
        assertTrue(json.startsWith("[") && json.endsWith("]"));
        assertTrue(json.contains("\\\"") || !json.contains("a\"b"), "引号应被转义");
    }
}
