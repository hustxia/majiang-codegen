package com.codegen.service.impl;

import com.codegen.entity.GenMemoryPolicy;
import com.codegen.vo.MemoryPolicyVO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** V10.6 记忆治理纯规则：白名单解析（fail-closed）、凭据扫描、清理结论。 */
class MemoryGovernanceRulesTest {

    private GenMemoryPolicy policy(long projectId, String sourceType, int allowed) {
        GenMemoryPolicy p = new GenMemoryPolicy();
        p.setId(projectId * 100 + allowed);
        p.setProjectId(projectId);
        p.setSourceType(sourceType);
        p.setAllowed(allowed);
        p.setScopeDesc("范围:" + sourceType);
        p.setReason("理由:" + allowed);
        return p;
    }

    @Test
    @DisplayName("白名单：无策略行 → 默认拒绝（fail-closed）")
    void defaultDenyWhenNoRow() {
        MemoryPolicyVO vo = MemoryGovernanceRules.effectivePolicy(List.of(), 1L, "GATE_REPORT");
        assertFalse(vo.getAllowed());
        assertEquals(MemoryGovernanceRules.SCOPE_DEFAULT_DENY, vo.getScope());
        assertFalse(vo.getOverride());
        assertTrue(vo.getReason().contains("fail-closed"));
    }

    @Test
    @DisplayName("白名单：仅全局行 → 命中 GLOBAL；未知来源不参与判定")
    void globalRow() {
        List<GenMemoryPolicy> rows = List.of(policy(0L, "CONSTITUTION", 1), policy(0L, "MANUAL", 0));
        MemoryPolicyVO c = MemoryGovernanceRules.effectivePolicy(rows, 7L, "CONSTITUTION");
        assertTrue(c.getAllowed());
        assertEquals(MemoryGovernanceRules.SCOPE_GLOBAL, c.getScope());
        assertFalse(c.getOverride());

        MemoryPolicyVO m = MemoryGovernanceRules.effectivePolicy(rows, 7L, "MANUAL");
        assertFalse(m.getAllowed());
        assertEquals(MemoryGovernanceRules.SCOPE_GLOBAL, m.getScope());
    }

    @Test
    @DisplayName("白名单：项目级覆盖优先于全局（允许→拒绝、拒绝→允许都生效）")
    void projectOverridesGlobal() {
        List<GenMemoryPolicy> rows = List.of(
                policy(0L, "GATE_REPORT", 1),
                policy(5L, "GATE_REPORT", 0),
                policy(0L, "INSPECT_SIGN", 0),
                policy(5L, "INSPECT_SIGN", 1));
        MemoryPolicyVO denied = MemoryGovernanceRules.effectivePolicy(rows, 5L, "GATE_REPORT");
        assertFalse(denied.getAllowed());
        assertEquals(MemoryGovernanceRules.SCOPE_PROJECT, denied.getScope());
        assertTrue(denied.getOverride());

        MemoryPolicyVO allowed = MemoryGovernanceRules.effectivePolicy(rows, 5L, "INSPECT_SIGN");
        assertTrue(allowed.getAllowed());
        assertEquals(MemoryGovernanceRules.SCOPE_PROJECT, allowed.getScope());

        // 别的项目不受项目 5 覆盖影响
        MemoryPolicyVO other = MemoryGovernanceRules.effectivePolicy(rows, 6L, "GATE_REPORT");
        assertTrue(other.getAllowed());
        assertEquals(MemoryGovernanceRules.SCOPE_GLOBAL, other.getScope());
        assertFalse(other.getOverride());
    }

    @Test
    @DisplayName("白名单：有效策略固定返回 5 类来源且顺序稳定")
    void effectivePoliciesFixedOrder() {
        List<MemoryPolicyVO> list = MemoryGovernanceRules.effectivePolicies(List.of(), 1L);
        assertEquals(5, list.size());
        assertEquals(List.of("CONSTITUTION", "GATE_REPORT", "INSPECT_SIGN", "RELEASE_CHAIN", "MANUAL"),
                list.stream().map(MemoryPolicyVO::getSourceType).toList());
        assertTrue(list.stream().noneMatch(MemoryPolicyVO::getAllowed));
    }

    @Test
    @DisplayName("凭据扫描：密码/密钥/私钥/连接串命中")
    void scanSensitiveHits() {
        assertEquals("password赋值", MemoryGovernanceRules.scanSensitive("数据库配置 password=Abc123456"));
        assertNotNull(MemoryGovernanceRules.scanSensitive("client_secret: s3cr3t-value"));
        assertNotNull(MemoryGovernanceRules.scanSensitive("access_token=eyJhbGciOi"));
        assertNotNull(MemoryGovernanceRules.scanSensitive("api_key=sk-1234567890abcdefghij"));
        assertEquals("私钥块", MemoryGovernanceRules.scanSensitive("-----BEGIN RSA PRIVATE KEY-----\nMIIE..."));
        assertEquals("中文密码赋值", MemoryGovernanceRules.scanSensitive("生产库密码：Root@2026"));
        assertEquals("连接串凭据", MemoryGovernanceRules.scanSensitive("jdbc:mysql://root:root@127.0.0.1:3306/gen"));
    }

    @Test
    @DisplayName("凭据扫描：规范类描述不误伤")
    void scanSensitiveNoFalsePositive() {
        assertNull(MemoryGovernanceRules.scanSensitive("金额字段统一使用 bigint 按分存储，禁止用 double/float"));
        assertNull(MemoryGovernanceRules.scanSensitive("密码必须加密存储，不得明文落库；口令长度不少于 12 位"));
        assertNull(MemoryGovernanceRules.scanSensitive("枚举必须三处同步：数据字典表、后端枚举类、前端字典 JSON"));
        assertNull(MemoryGovernanceRules.scanSensitive(""));
        assertNull(MemoryGovernanceRules.scanSensitive(null));
    }

    @Test
    @DisplayName("清理结论：剩余 0 且无泄漏 → CLEARED；否则 LEAKED")
    void verdict() {
        assertEquals("CLEARED", MemoryGovernanceRules.verdict(0, List.of()));
        assertEquals("CLEARED", MemoryGovernanceRules.verdict(0, null));
        assertEquals("LEAKED", MemoryGovernanceRules.verdict(1, List.of()));
        assertEquals("LEAKED", MemoryGovernanceRules.verdict(0, List.of("8801")));
    }
}
