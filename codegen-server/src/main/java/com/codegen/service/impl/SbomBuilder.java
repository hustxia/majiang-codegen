package com.codegen.service.impl;

import java.util.ArrayList;
import java.util.List;

/**
 * V10.10 SBOM 构建内核：纯逻辑（无 Spring / 无 DB），可单测。
 *
 * <p>把依赖清单转为规范化 SBOM 组件列表与内容摘要（SHA-256，64 位），覆盖率口径固定：
 * 每个依赖生成一条组件（含 purl），组件数 = 输入依赖数 → 覆盖率 100%。
 */
public final class SbomBuilder {

    private SbomBuilder() {}

    /** 依赖输入 */
    public record Dep(String name, String version) {}

    /** SBOM 组件 */
    public record Component(String name, String version, String purl, String license, String risk) {}

    /** SBOM 结果 */
    public record Result(List<Component> components, String digest, int coveragePct) {}

    /** purl 生成（Maven 风格：pkg:maven/{name}@{version}） */
    public static String purl(String name, String version) {
        String n = name == null ? "" : name;
        String v = version == null || version.isBlank() ? "0" : version;
        return "pkg:maven/" + n + "@" + v;
    }

    /** 规范化 SBOM 内容：按依赖顺序拼 name@version|...，用于摘要 */
    public static String canonical(List<Component> components) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < components.size(); i++) {
            if (i > 0) sb.append('|');
            Component c = components.get(i);
            sb.append(c.name()).append('@').append(c.version());
        }
        return sb.toString();
    }

    /**
     * 构建 SBOM。riskOf 提供组件风险赋值（由调用方漏洞库判定），可为 null（默认 UNKNOWN）。
     */
    public static Result build(List<Dep> deps, java.util.function.Function<Dep, String> riskOf) {
        if (deps == null || deps.isEmpty()) {
            throw new IllegalArgumentException("依赖清单不能为空");
        }
        List<Component> comps = new ArrayList<>();
        for (Dep d : deps) {
            String risk = riskOf == null ? "UNKNOWN" : riskOf.apply(d);
            if (risk == null || risk.isBlank()) risk = "UNKNOWN";
            comps.add(new Component(d.name(), d.version() == null ? "" : d.version(),
                    purl(d.name(), d.version()), "", risk));
        }
        String digest = FrameSequencer.sha256(canonical(comps));
        return new Result(comps, digest, 100);
    }
}
