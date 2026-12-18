package com.codegen.service.impl;

import com.codegen.entity.GenMemoryPolicy;
import com.codegen.vo.MemoryPolicyVO;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * V10.6 记忆治理纯规则（无 Spring、无 DB，便于单测）：
 * <ul>
 *   <li>白名单解析：项目级行 &gt; 全局行（project_id=0）&gt; 无行 = 拒绝（fail-closed）</li>
 *   <li>凭据扫描：写入前拦截密码/密钥/令牌等凭据片段（N6 不采集凭据）</li>
 *   <li>清理结论：剩余 0 且无泄漏命中 → CLEARED，否则 LEAKED</li>
 * </ul>
 */
public final class MemoryGovernanceRules {

    public static final String SCOPE_PROJECT = "PROJECT";
    public static final String SCOPE_GLOBAL = "GLOBAL";
    public static final String SCOPE_DEFAULT_DENY = "DEFAULT_DENY";

    /** 已知采集来源（与 MemoryServiceImpl.capture 的 4 类自动捕获 + 手工 MANUAL 一一对应） */
    public static final List<String> SOURCE_TYPES =
            List.of("CONSTITUTION", "GATE_REPORT", "INSPECT_SIGN", "RELEASE_CHAIN", "MANUAL");

    /** 凭据模式：label → regex（命中即拒写） */
    private static final Map<String, Pattern> SENSITIVE_RULES = new LinkedHashMap<>();

    static {
        SENSITIVE_RULES.put("password赋值", Pattern.compile("(?i)\\b(password|passwd|pwd)\\s*[:=]\\s*\\S+"));
        SENSITIVE_RULES.put("secret赋值", Pattern.compile("(?i)\\b(client[_-]?secret|secret)\\s*[:=]\\s*\\S+"));
        SENSITIVE_RULES.put("token赋值", Pattern.compile("(?i)\\b(access[_-]?token|refresh[_-]?token|auth[_-]?token|token)\\s*[:=]\\s*\\S+"));
        SENSITIVE_RULES.put("apiKey赋值", Pattern.compile("(?i)\\b(api[_-]?key|access[_-]?key(?:[_-]?id)?|app[_-]?secret)\\s*[:=]\\s*\\S+"));
        SENSITIVE_RULES.put("私钥块", Pattern.compile("-----BEGIN [A-Z ]*PRIVATE KEY-----"));
        SENSITIVE_RULES.put("sk密钥", Pattern.compile("\\bsk-[A-Za-z0-9]{16,}"));
        SENSITIVE_RULES.put("中文密码赋值", Pattern.compile("密码\\s*[:=：]\\s*\\S+"));
        SENSITIVE_RULES.put("连接串凭据", Pattern.compile("(?i)://[^/\\s:@]+:[^/\\s@]+@"));
    }

    private MemoryGovernanceRules() {
    }

    public static boolean isKnownSource(String sourceType) {
        return sourceType != null && SOURCE_TYPES.contains(sourceType);
    }

    /**
     * 凭据扫描。
     *
     * @return 命中的规则名；未命中返回 null
     */
    public static String scanSensitive(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        for (Map.Entry<String, Pattern> e : SENSITIVE_RULES.entrySet()) {
            if (e.getValue().matcher(text).find()) {
                return e.getKey();
            }
        }
        return null;
    }

    /**
     * 解析单个来源的有效策略：项目级行（projectId&gt;0）优先，其次全局行（project_id=0），都没有则拒绝。
     */
    public static MemoryPolicyVO effectivePolicy(List<GenMemoryPolicy> rows, Long projectId, String sourceType) {
        long pid = projectId == null ? 0L : projectId;
        GenMemoryPolicy projectRow = null;
        GenMemoryPolicy globalRow = null;
        if (rows != null) {
            for (GenMemoryPolicy r : rows) {
                if (r == null || !sourceType.equals(r.getSourceType())) {
                    continue;
                }
                long rp = r.getProjectId() == null ? 0L : r.getProjectId();
                if (pid > 0 && rp == pid) {
                    projectRow = r;
                } else if (rp == GenMemoryPolicy.GLOBAL_PROJECT) {
                    globalRow = r;
                }
            }
        }
        MemoryPolicyVO vo = new MemoryPolicyVO();
        vo.setSourceType(sourceType);
        vo.setOverride(projectRow != null);
        GenMemoryPolicy hit = projectRow != null ? projectRow : globalRow;
        if (hit == null) {
            vo.setAllowed(false);
            vo.setScope(SCOPE_DEFAULT_DENY);
            vo.setScopeDesc("");
            vo.setReason("未配置白名单策略，默认拒绝（fail-closed）");
            return vo;
        }
        boolean allowed = hit.getAllowed() != null && hit.getAllowed() == 1;
        vo.setAllowed(allowed);
        vo.setScope(projectRow != null ? SCOPE_PROJECT : SCOPE_GLOBAL);
        vo.setPolicyId(hit.getId());
        vo.setScopeDesc(hit.getScopeDesc() == null ? "" : hit.getScopeDesc());
        vo.setReason(hit.getReason() == null ? "" : hit.getReason());
        return vo;
    }

    /** 5 类已知来源逐项给出有效判定（顺序固定，便于前端稳定展示） */
    public static List<MemoryPolicyVO> effectivePolicies(List<GenMemoryPolicy> rows, Long projectId) {
        List<MemoryPolicyVO> list = new ArrayList<>();
        for (String st : SOURCE_TYPES) {
            list.add(effectivePolicy(rows, projectId, st));
        }
        return list;
    }

    /** 清理结论：剩余 0 条且无泄漏命中 → CLEARED；否则 LEAKED */
    public static String verdict(int remainingCount, List<String> leakedIds) {
        boolean leaked = leakedIds != null && !leakedIds.isEmpty();
        return remainingCount <= 0 && !leaked ? "CLEARED" : "LEAKED";
    }
}
