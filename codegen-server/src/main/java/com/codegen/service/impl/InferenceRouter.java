package com.codegen.service.impl;

import com.codegen.entity.GenInferRoutePolicy;

import java.util.List;

/**
 * V10.8 云边分层推理路由内核：纯逻辑（无 Spring / 无 DB），可单测。
 *
 * <p>铁律：
 * <ul>
 *   <li>敏感任务（sensitivity=SENSITIVE 或 taskType=SENSITIVE）100% 走本地，策略误配云也强制纠正（fail-safe）。</li>
 *   <li>复杂任务（策略 CLOUD）走云；本地不具备能力时强制走云。</li>
 *   <li>离线状态：本地任务可执行（OK）；需云任务标记 OFFLINE_BLOCKED，不静默失败。</li>
 *   <li>本地执行失败 → 回落云端（FALLBACK_CLOUD）并记录，不阻断流水线。</li>
 * </ul>
 */
public final class InferenceRouter {

    public static final String LOCAL_MODEL = "local:qwen2.5-coder:7b";
    public static final String CLOUD_MODEL = "cloud:strong-model";

    private InferenceRouter() {}

    /** 决策结果 */
    public record Decision(String decision, String model, String reason,
                           boolean offline, boolean fallback, boolean success) {}

    /**
     * @param taskType     任务类型（须为已知类型，调用方先校验）
     * @param sensitivity  SENSITIVE / NORMAL
     * @param policies     路由策略表（调用方从 DB 查启用行传入）
     * @param offline      是否离线
     * @param localCapable 本地是否具备该任务能力
     * @param localWillFail 模拟本地执行是否失败（用于回落演练；默认 false）
     */
    public static Decision route(String taskType, String sensitivity, List<GenInferRoutePolicy> policies,
                                 boolean offline, boolean localCapable, boolean localWillFail) {
        boolean sensitive = "SENSITIVE".equalsIgnoreCase(sensitivity)
                || "SENSITIVE".equalsIgnoreCase(taskType);

        // 找到该任务类型启用的策略首选层
        String preferred = null;
        if (policies != null) {
            for (GenInferRoutePolicy p : policies) {
                if (p != null && p.getEnabled() != null && p.getEnabled() == 1
                        && taskType != null && taskType.equalsIgnoreCase(p.getTaskType())) {
                    preferred = p.getPreferredTier();
                    break;
                }
            }
        }
        if (preferred == null) {
            preferred = "AUTO";
        }

        // 1) 敏感任务：强制本地，无视策略
        if (sensitive) {
            if (!localCapable) {
                // 本地无能力但敏感——仍不越界上云，标记离线阻断以外的云禁止；此处按 fail-safe 走本地并记 reason
                return new Decision("LOCAL", LOCAL_MODEL,
                        "敏感任务强制本地（fail-safe），即使本地能力标志为 false 也不上云", offline, false, true);
            }
            if (offline) {
                return new Decision("LOCAL", LOCAL_MODEL, "敏感任务 + 离线：本地执行，不上云", true, false, true);
            }
            if (localWillFail) {
                // 敏感任务本地失败：不允许回落云（会泄露），标记失败但不泄密——用本地重试语义，success=false
                return new Decision("LOCAL", LOCAL_MODEL, "敏感任务本地失败，禁止回落云端（防泄露），需人工介入", false, false, false);
            }
            return new Decision("LOCAL", LOCAL_MODEL, "敏感任务强制本地（策略误配云已纠正）", offline, false, true);
        }

        // 2) 非敏感：按策略首选层
        boolean wantCloud = "CLOUD".equalsIgnoreCase(preferred);
        if (!localCapable && !wantCloud) {
            wantCloud = true; // 本地无能力 → 改走云
        }
        if (wantCloud) {
            if (offline) {
                return new Decision("OFFLINE_BLOCKED", CLOUD_MODEL,
                        "任务需云端但当前离线，阻断并等待联网（不静默失败）", true, false, false);
            }
            return new Decision("CLOUD", CLOUD_MODEL,
                    "复杂/需云任务走云端强模型（首选层=" + preferred + "）", false, false, true);
        }

        // 3) 本地任务
        if (localWillFail) {
            if (offline) {
                return new Decision("OFFLINE_BLOCKED", CLOUD_MODEL,
                        "本地执行失败且离线，无法回落云端", true, true, false);
            }
            return new Decision("FALLBACK_CLOUD", CLOUD_MODEL,
                    "本地执行失败，回落云端强模型（不阻断流水线）", false, true, true);
        }
        return new Decision("LOCAL", LOCAL_MODEL,
                "高频/常规任务走本地，离线可用（首选层=" + preferred + "）", offline, false, true);
    }
}
