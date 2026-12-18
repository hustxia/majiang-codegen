package com.codegen.service.impl;

import com.codegen.entity.GenSpecSnippet;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** V10.7 上下文工程内核单测：压缩降幅 / 契约保护 / token 口径 / 规范命中 / 预算 */
class ContextEngineeringTest {

    @Test
    @DisplayName("token 口径：中文1字1token，其余4字符1token，可复现")
    void tokenEstimate() {
        assertEquals(4, ContextCompressor.estimateTokens("中文三字"));
        assertEquals(1, ContextCompressor.estimateTokens("abcd"));
        assertEquals(2, ContextCompressor.estimateTokens("abcde"));
        assertEquals(0, ContextCompressor.estimateTokens(""));
    }

    @Test
    @DisplayName("模板变量提取：{{var}} 与 ${var} 去重保序")
    void extractVariables() {
        Set<String> v = ContextCompressor.extractVariables("SELECT * FROM {{table}} WHERE ${col} = {{table}}");
        assertEquals(2, v.size());
        assertTrue(v.contains("table"));
        assertTrue(v.contains("col"));
    }

    @Test
    @DisplayName("压缩：冗余上下文 token 降幅 ≥ 20%，且契约字段集合不变")
    void compressReducesTokensAndKeepsContract() {
        String raw = String.join("\n",
                "// 这是自动生成的注释行，含有大量冗余说明文字用于测试压缩效果是否达标",
                "# configuration for the generator pipeline, ignore this comment line",
                "", "", "",
                "SELECT * FROM {{table}}    WHERE    ${column}   =   1;",
                "  ",
                "log line repeated below",
                "log line repeated below",
                "log line repeated below",
                "// 模板变量 {{table}} 出现在注释中，必须保留",
                "生成用户订单表的查询   这是一个中文说明文字用于占据token",
                "log line repeated below");
        ContextCompressor.Result r = ContextCompressor.compress(raw, true);
        assertEquals(Set.of("table", "column"), r.variables());
        assertTrue(r.contractOk(), "契约必须不破");
        assertTrue(r.reductionPct() >= 20.0, "降幅应≥20%，实际=" + r.reductionPct());
        assertTrue(r.compressed().contains("{{table}}"));
        assertTrue(r.compressed().contains("${column}"));
        assertTrue(r.steps().stream().anyMatch(s -> s.startsWith("fold-repeat-lines:")));
    }

    @Test
    @DisplayName("边界：空上下文抛异常；纯空白压缩后为空抛异常")
    void compressRejectsEmpty() {
        assertThrows(IllegalArgumentException.class, () -> ContextCompressor.compress("   \n  ", true));
        assertThrows(IllegalArgumentException.class, () -> ContextCompressor.compress(null, true));
    }

    @Test
    @DisplayName("规范注入：按文件关键词命中前端规范，低 token")
    void injectHitsFrontendSpecs() {
        List<GenSpecSnippet> pool = pool();
        SpecInjector.Result r = SpecInjector.inject("FRONTEND", "src/views/order/dialog.vue modal confirm", pool, 0);
        assertTrue(r.hits().stream().anyMatch(h -> h.snippetKey().equals("dialog")));
        assertFalse(r.hits().stream().anyMatch(h -> h.snippetKey().equals("springboot3-jakarta")));
        assertTrue(r.injected().contains("spec: dialog"));
        assertTrue(r.injectedTokens() > 0);
    }

    @Test
    @DisplayName("规范注入：token 预算限制，超出记 skipped 并给理由")
    void injectRespectsBudget() {
        List<GenSpecSnippet> pool = pool();
        SpecInjector.Result r = SpecInjector.inject("FRONTEND", "", pool, 40);
        assertTrue(r.injectedTokens() <= 40, "注入token不得超预算");
        assertTrue(r.skippedTokens() >= 0);
        assertFalse(r.reasons().isEmpty());
    }

    @Test
    @DisplayName("规范注入：无关键词命中时按场景注入全部启用片段；禁用片段不注入")
    void injectNoMatchAndDisabled() {
        List<GenSpecSnippet> pool = pool();
        pool.get(0).setEnabled(0);
        SpecInjector.Result r = SpecInjector.inject("FRONTEND", "zzz-unknown-keyword", pool, 0);
        assertTrue(r.hits().stream().noneMatch(h -> h.snippetKey().equals("view-transitions")), "禁用片段不得注入");
    }

    private static List<GenSpecSnippet> pool() {
        List<GenSpecSnippet> list = new ArrayList<>();
        list.add(snip("view-transitions", "FRONTEND", 42, 10, 1, "startViewTransition 用法"));
        list.add(snip("dialog", "FRONTEND", 34, 30, 1, "dialog showModal 用法"));
        list.add(snip("popover", "FRONTEND", 38, 20, 1, "popover 用法"));
        list.add(snip("container-queries", "FRONTEND", 40, 40, 1, "container 用法"));
        list.add(snip("springboot3-jakarta", "BACKEND", 36, 10, 1, "jakarta 用法"));
        return list;
    }

    private static GenSpecSnippet snip(String key, String scene, int cost, int priority, int enabled, String content) {
        GenSpecSnippet s = new GenSpecSnippet();
        s.setSnippetKey(key);
        s.setTitle(key);
        s.setScene(scene);
        s.setTokenCost(cost);
        s.setPriority(priority);
        s.setEnabled(enabled);
        s.setContent(content);
        return s;
    }
}
