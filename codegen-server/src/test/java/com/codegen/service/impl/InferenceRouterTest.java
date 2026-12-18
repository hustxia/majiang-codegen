package com.codegen.service.impl;

import com.codegen.entity.GenInferRoutePolicy;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** V10.8 云边推理路由内核单测 */
class InferenceRouterTest {

    @Test
    @DisplayName("敏感任务 100% 走本地：策略误配云也被纠正")
    void sensitiveAlwaysLocal() {
        List<GenInferRoutePolicy> p = new ArrayList<>();
        p.add(policy("SENSITIVE", "SENSITIVE", "CLOUD")); // 故意误配云
        InferenceRouter.Decision d = InferenceRouter.route("SENSITIVE", "SENSITIVE", p, false, true, false);
        assertEquals("LOCAL", d.decision());
        assertEquals(InferenceRouter.LOCAL_MODEL, d.model());
        assertTrue(d.reason().contains("纠正") || d.reason().contains("强制"));
    }

    @Test
    @DisplayName("敏感度标志为 SENSITIVE 的普通任务也强制本地")
    void sensitivityFlagForcesLocal() {
        InferenceRouter.Decision d = InferenceRouter.route("CHAT", "SENSITIVE", policies(), false, true, false);
        assertEquals("LOCAL", d.decision());
    }

    @Test
    @DisplayName("复杂/需云任务走云；本地无能力也强制走云")
    void complexTaskGoesCloud() {
        InferenceRouter.Decision d = InferenceRouter.route("CHAT", "NORMAL", policies(), false, true, false);
        assertEquals("CLOUD", d.decision());
        assertEquals(InferenceRouter.CLOUD_MODEL, d.model());
        InferenceRouter.Decision noLocal = InferenceRouter.route("GENERATE", "NORMAL", policies(), false, false, false);
        assertEquals("CLOUD", noLocal.decision());
    }

    @Test
    @DisplayName("离线：本地任务可执行（OK），需云任务 OFFLINE_BLOCKED")
    void offlineBehavior() {
        InferenceRouter.Decision local = InferenceRouter.route("MODELING", "NORMAL", policies(), true, true, false);
        assertEquals("LOCAL", local.decision());
        assertTrue(local.offline());
        assertTrue(local.success());
        InferenceRouter.Decision cloud = InferenceRouter.route("CHAT", "NORMAL", policies(), true, true, false);
        assertEquals("OFFLINE_BLOCKED", cloud.decision());
        assertFalse(cloud.success());
    }

    @Test
    @DisplayName("本地失败回落云端：联网 FALLBACK_CLOUD 成功；离线无法回落")
    void fallbackOnLocalFailure() {
        InferenceRouter.Decision fb = InferenceRouter.route("GENERATE", "NORMAL", policies(), false, true, true);
        assertEquals("FALLBACK_CLOUD", fb.decision());
        assertTrue(fb.fallback());
        assertTrue(fb.success());
        InferenceRouter.Decision blocked = InferenceRouter.route("GENERATE", "NORMAL", policies(), true, true, true);
        assertEquals("OFFLINE_BLOCKED", blocked.decision());
        assertFalse(blocked.success());
    }

    @Test
    @DisplayName("敏感任务本地失败禁止回落云端（防泄露）")
    void sensitiveFailsWithoutCloudFallback() {
        InferenceRouter.Decision d = InferenceRouter.route("SENSITIVE", "SENSITIVE", policies(), false, true, true);
        assertEquals("LOCAL", d.decision());
        assertFalse(d.fallback());
        assertFalse(d.success());
        assertTrue(d.reason().contains("禁止回落"));
    }

    @Test
    @DisplayName("无策略默认 AUTO：普通任务走本地")
    void noPolicyDefaultsLocal() {
        InferenceRouter.Decision d = InferenceRouter.route("VERIFY", "NORMAL", List.of(), false, true, false);
        assertEquals("LOCAL", d.decision());
    }

    private static List<GenInferRoutePolicy> policies() {
        List<GenInferRoutePolicy> list = new ArrayList<>();
        list.add(policy("SENSITIVE", "SENSITIVE", "LOCAL"));
        list.add(policy("MODELING", "NORMAL", "LOCAL"));
        list.add(policy("GENERATE", "NORMAL", "LOCAL"));
        list.add(policy("VERIFY", "NORMAL", "LOCAL"));
        list.add(policy("CHAT", "NORMAL", "CLOUD"));
        return list;
    }

    private static GenInferRoutePolicy policy(String task, String sens, String tier) {
        GenInferRoutePolicy p = new GenInferRoutePolicy();
        p.setTaskType(task); p.setSensitivity(sens); p.setPreferredTier(tier); p.setEnabled(1);
        return p;
    }
}
