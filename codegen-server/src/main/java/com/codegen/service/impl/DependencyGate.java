package com.codegen.service.impl;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * V10.10 依赖门禁内核：纯逻辑（无 Spring / 无 DB），可单测。
 *
 * <p>内置已知高危漏洞库（对标 trivy 的精简版，N3 不引入商业服务）；扫描硬编码密钥模式并给文件:行定位；
 * 按严重度产出门禁结论：CRITICAL/HIGH → BLOCK，MEDIUM/LOW → WARN，无发现 → PASS；误报申诉可把发现置 WAIVED。
 */
public final class DependencyGate {

    private DependencyGate() {}

    /** 漏洞库条目：组件名前缀 → CVE/严重度/说明 */
    public record Vuln(String namePrefix, String cve, String severity, String title) {}

    /** 内置漏洞库（小写 namePrefix 匹配） */
    public static final List<Vuln> VULN_DB = List.of(
            new Vuln("log4j-core", "CVE-2021-44228", "CRITICAL", "Log4Shell 远程代码执行"),
            new Vuln("spring4shell", "CVE-2022-22965", "CRITICAL", "Spring4Shell RCE"),
            new Vuln("fastjson", "CVE-2022-25845", "HIGH", "Fastjson 反序列化"),
            new Vuln("commons-collections", "CVE-2015-7501", "MEDIUM", "CommonsCollections 反序列化"),
            new Vuln("jackson-databind", "CVE-2020-36518", "HIGH", "Jackson 栈溢出"));

    /** 密钥模式 */
    private static final Pattern[] SECRET_PATTERNS = {
            Pattern.compile("(?i)(password|passwd|pwd)\\s*=\\s*[\"'][^\"']+[\"']"),
            Pattern.compile("(?i)(secret|client_secret)\\s*=\\s*[\"'][^\"']+[\"']"),
            Pattern.compile("(?i)(api[_-]?key|access[_-]?key)\\s*=\\s*[\"'][^\"']+[\"']"),
            Pattern.compile("(?i)token\\s*=\\s*[\"'][^\"']+[\"']"),
            Pattern.compile("-----BEGIN (RSA |EC |OPENSSH )?PRIVATE KEY-----"),
            Pattern.compile("sk-[A-Za-z0-9]{16,}"),
    };

    /** 代码片段 */
    public record Snippet(String file, int line, String text) {}

    /** 发现 */
    public record Finding(String type, String name, String severity, String cve,
                          String location, String title, String status) {}

    /** 门禁结果 */
    public record Result(List<Finding> findings, int vulnCritical, int vulnHigh, int vulnWarn,
                         int secretHits, String verdict) {}

    /** 组件风险赋值函数（供 SbomBuilder 用） */
    public static String riskOf(SbomBuilder.Dep dep) {
        String n = dep.name() == null ? "" : dep.name().toLowerCase(Locale.ROOT);
        String highest = "CLEAR";
        int rank = rank("CLEAR");
        for (Vuln v : VULN_DB) {
            if (n.contains(v.namePrefix())) {
                if (rank(v.severity()) > rank) { highest = v.severity(); rank = rank(v.severity()); }
            }
        }
        return highest;
    }

    private static int rank(String sev) {
        return switch (sev == null ? "" : sev.toUpperCase(Locale.ROOT)) {
            case "CRITICAL" -> 4;
            case "HIGH" -> 3;
            case "MEDIUM" -> 2;
            case "LOW" -> 1;
            default -> 0;
        };
    }

    /**
     * 扫描：依赖漏洞 + 密钥命中。
     *
     * @param deps 依赖清单
     * @param snippets 代码片段（可为 null）
     * @param waivedIds 已申诉发现的 key 集合（type:name/location），命中则置 WAIVED
     */
    public static Result scan(List<SbomBuilder.Dep> deps, List<Snippet> snippets, java.util.Set<String> waivedIds) {
        List<Finding> findings = new ArrayList<>();
        int critical = 0, high = 0, warn = 0;

        if (deps != null) {
            for (SbomBuilder.Dep d : deps) {
                String n = d.name() == null ? "" : d.name().toLowerCase(Locale.ROOT);
                for (Vuln v : VULN_DB) {
                    if (!n.contains(v.namePrefix())) continue;
                    String key = "VULN:" + d.name() + ":" + v.cve();
                    String status = waivedIds != null && waivedIds.contains(key) ? "WAIVED" : "OPEN";
                    findings.add(new Finding("VULN", d.name(), v.severity(), v.cve(),
                            "deps:" + d.name() + "@" + (d.version() == null ? "" : d.version()), v.title(), status));
                    if ("WAIVED".equals(status)) continue;
                    switch (v.severity()) {
                        case "CRITICAL" -> critical++;
                        case "HIGH" -> high++;
                        default -> warn++;
                    }
                }
            }
        }

        int secretHits = 0;
        if (snippets != null) {
            for (Snippet s : snippets) {
                if (s == null || s.text() == null) continue;
                boolean hit = false;
                for (Pattern p : SECRET_PATTERNS) {
                    if (p.matcher(s.text()).find()) { hit = true; break; }
                }
                if (hit) {
                    String key = "SECRET:" + s.file() + ":" + s.line();
                    String status = waivedIds != null && waivedIds.contains(key) ? "WAIVED" : "OPEN";
                    findings.add(new Finding("SECRET", "hardcoded-secret", "HIGH", "",
                            s.file() + ":" + s.line(), "疑似硬编码密钥", status));
                    if (!"WAIVED".equals(status)) secretHits++;
                }
            }
        }

        String verdict;
        if (critical > 0 || high > 0 || secretHits > 0) verdict = "BLOCK";
        else if (warn > 0) verdict = "WARN";
        else verdict = "PASS";
        return new Result(findings, critical, high, warn, secretHits, verdict);
    }

    /** 发现 key（用于申诉） */
    public static String findingKey(Finding f) {
        if ("VULN".equals(f.type())) return "VULN:" + f.name() + ":" + f.cve();
        return "SECRET:" + f.location();
    }

    /** 把 findings 序列化成可存储 JSON 数组（不依赖 jackson，纯字符串拼接，转义引号/反斜杠） */
    public static String toJson(List<Finding> findings) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < findings.size(); i++) {
            if (i > 0) sb.append(',');
            Finding f = findings.get(i);
            sb.append('{')
              .append("\"type\":\"").append(esc(f.type())).append("\",")
              .append("\"name\":\"").append(esc(f.name())).append("\",")
              .append("\"severity\":\"").append(esc(f.severity())).append("\",")
              .append("\"cve\":\"").append(esc(f.cve())).append("\",")
              .append("\"location\":\"").append(esc(f.location())).append("\",")
              .append("\"title\":\"").append(esc(f.title())).append("\",")
              .append("\"status\":\"").append(esc(f.status())).append("\"")
              .append('}');
        }
        return sb.append(']').toString();
    }

    private static String esc(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
