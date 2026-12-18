package com.codegen.service.impl;

import com.codegen.entity.GenSpecSnippet;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * V10.7 规范热注入器：纯逻辑（无 Spring / 无 DB）。
 *
 * <p>根据目标场景 + 生成文件清单，命中相关的最新规范片段，低 token 注入。
 * 命中基于文件名/内容关键词与规范 key 的映射，命中即注入该片段正文（tokenCost 由片段自带）。
 */
public final class SpecInjector {

    private SpecInjector() {}

    /** 文件关键词 → 规范 key 命中映射（大小写不敏感，命中任一关键词即注入该规范） */
    private static final Map<String, List<String>> KEYWORDS = new LinkedHashMap<>();
    static {
        KEYWORDS.put("view-transitions", List.of("viewtransition", "transition", "route", "router", "navigate"));
        KEYWORDS.put("popover", List.of("popover", "dropdown", "tooltip", "menu", "浮层", "下拉"));
        KEYWORDS.put("dialog", List.of("dialog", "modal", "confirm", "弹窗", "模态"));
        KEYWORDS.put("container-queries", List.of("responsive", "media", "container", "card", "grid", "响应式"));
        KEYWORDS.put("css-nesting", List.of("css", "style", "scss", "less", "样式"));
        KEYWORDS.put("structured-clone", List.of("clone", "copy", "deepcopy", "深拷贝"));
        KEYWORDS.put("springboot3-jakarta", List.of("controller", "service", "spring", "boot", "java", "后端"));
        KEYWORDS.put("mybatis-plus-logic", List.of("mapper", "entity", "sql", "deleted", "数据库"));
    }

    /** 命中结果 */
    public record Hit(String snippetKey, String title, int tokenCost) {}

    /** 注入结果 */
    public record Result(List<Hit> hits, String injected, int injectedTokens,
                         int skippedTokens, List<String> reasons) {}

    /**
     * @param scene 目标场景 FRONTEND/BACKEND/GENERAL
     * @param files 生成文件清单/片段描述（可为 null，表示无明确文件 → 按场景注入全部启用片段）
     * @param snippets 库中启用/全部规范片段（调用方传，通常先过滤 enabled=1）
     * @param budget token 预算上限（0 表示不限）
     */
    public static Result inject(String scene, String files, List<GenSpecSnippet> snippets, int budget) {
        List<GenSpecSnippet> pool = new ArrayList<>();
        if (snippets != null) {
            for (GenSpecSnippet s : snippets) {
                if (s != null && s.getEnabled() != null && s.getEnabled() == 1
                        && (scene == null || scene.isBlank() || scene.equalsIgnoreCase(s.getScene())
                            || "GENERAL".equalsIgnoreCase(s.getScene()))) {
                    pool.add(s);
                }
            }
        }
        pool.sort(Comparator.comparingInt((GenSpecSnippet s) ->
                s.getPriority() == null ? 999 : s.getPriority())
                .thenComparing(GenSpecSnippet::getSnippetKey));

        String hay = files == null ? "" : files.toLowerCase();
        List<Hit> hits = new ArrayList<>();
        StringBuilder injected = new StringBuilder();
        List<String> reasons = new ArrayList<>();
        int used = 0, skipped = 0;

        for (GenSpecSnippet s : pool) {
            boolean matched = hay.isEmpty() || matches(s.getSnippetKey(), hay);
            if (!matched) {
                continue;
            }
            int cost = s.getTokenCost() == null ? 0 : s.getTokenCost();
            if (budget > 0 && used + cost > budget) {
                skipped += cost;
                reasons.add(s.getSnippetKey() + "：超出 token 预算(" + used + "+" + cost + ">" + budget + ")");
                continue;
            }
            hits.add(new Hit(s.getSnippetKey(), s.getTitle(), cost));
            injected.append("/* spec: ").append(s.getSnippetKey()).append(" */\n")
                    .append(s.getContent()).append('\n');
            used += cost;
        }
        if (hits.isEmpty()) {
            reasons.add("未命中任何规范片段（文件清单与规范关键词无交集，或场景无可注入规范）");
        }
        return new Result(hits, injected.toString(), used, skipped, reasons);
    }

    private static boolean matches(String key, String hayLower) {
        List<String> kws = KEYWORDS.get(key);
        if (kws == null) {
            return hayLower.contains(key.replace('-', ' ')) || hayLower.contains(key);
        }
        for (String kw : kws) {
            if (hayLower.contains(kw)) {
                return true;
            }
        }
        return false;
    }
}
