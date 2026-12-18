package com.codegen.service.impl;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * V10.7 上下文压缩器：纯逻辑（无 Spring / 无 DB），可单测。
 *
 * <p>设计铁律：
 * <ul>
 *   <li>只删冗余，不改语义；形如 {{var}} / ${var} 的模板变量视为契约字段，绝不删改。</li>
 *   <li>token 口径固定可复现：中日韩字符 1 字≈1 token，其余（含空白/符号）4 字符≈1 token，
 *       不依赖具体分词器。</li>
 *   <li>压缩前后变量集合必须完全一致，否则 contractOk=false（0 幻觉字段）。</li>
 * </ul>
 */
public final class ContextCompressor {

    private static final Pattern VAR = Pattern.compile("\\{\\{\\s*([A-Za-z0-9_.]+)\\s*\\}|\\$\\{\\s*([A-Za-z0-9_.]+)\\s*\\}");

    private ContextCompressor() {}

    /** token 估算（中文 1 字 1 token，其余 4 字符 1 token，向上取整） */
    public static int estimateTokens(String s) {
        if (s == null || s.isEmpty()) {
            return 0;
        }
        int cjk = 0, other = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= 0x4e00 && c <= 0x9fff) {
                cjk++;
            } else {
                other++;
            }
        }
        return cjk + (other + 3) / 4;
    }

    /** 提取模板变量（去重、保持出现顺序） */
    public static Set<String> extractVariables(String s) {
        Set<String> vars = new LinkedHashSet<>();
        if (s == null) {
            return vars;
        }
        Matcher m = VAR.matcher(s);
        while (m.find()) {
            vars.add(m.group(1) != null ? m.group(1) : m.group(2));
        }
        return vars;
    }

    /** 压缩结果 */
    public record Result(String compressed, int rawTokens, int compressedTokens,
                         double reductionPct, Set<String> variables,
                         boolean contractOk, List<String> steps) {}

    /**
     * 压缩主入口。
     *
     * @param raw 原始上下文
     * @param keepCommentLinesWithVar 含变量的注释行是否保留（默认应保留，保护契约）
     */
    public static Result compress(String raw, boolean keepCommentLinesWithVar) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("上下文不能为空");
        }
        List<String> steps = new ArrayList<>();
        Set<String> before = extractVariables(raw);
        int rawTokens = estimateTokens(raw);
        int rawChars = raw.length();

        String s = raw.replace("\r\n", "\n");
        // 1) 行尾空白
        StringBuilder tail = new StringBuilder();
        for (String line : s.split("\n", -1)) {
            tail.append(rtrim(line)).append('\n');
        }
        s = tail.toString();
        steps.add("trim-line-tail");

        // 2) 连续空行 → 单个空行（保留段落感，不牺牲可读性）
        s = s.replaceAll("\n{3,}", "\n\n");
        steps.add("collapse-blank-lines");

        // 3) 连续空格/tab → 单个空格
        s = s.replaceAll("[ \\t]{2,}", " ");
        steps.add("collapse-spaces");

        // 4) 删除纯注释行（// # -- 开头），但含模板变量的行保留
        StringBuilder noComment = new StringBuilder();
        int comments = 0;
        for (String line : s.split("\n", -1)) {
            String t = line.trim();
            boolean isComment = t.startsWith("//") || t.startsWith("#") || t.startsWith("--");
            if (isComment && !(keepCommentLinesWithVar && !extractVariables(line).isEmpty())) {
                comments++;
                continue;
            }
            noComment.append(line).append('\n');
        }
        s = noComment.toString();
        steps.add("drop-comment-lines:" + comments);

        // 5) 连续重复行折叠（≥2 连续相同 → 保留 1 行 + [xN]，日志风暴常见）
        StringBuilder dedup = new StringBuilder();
        int folded = 0;
        String prev = null;
        int run = 0;
        for (String line : s.split("\n", -1)) {
            if (line.equals(prev)) {
                run++;
            } else {
                flushRun(dedup, prev, run);
                folded += Math.max(0, run - 1);
                prev = line;
                run = 1;
            }
        }
        flushRun(dedup, prev, run);
        folded += Math.max(0, run - 1);
        s = dedup.toString();
        steps.add("fold-repeat-lines:" + folded);

        // 去掉末尾多余换行（不影响 token 口径明显，保证可读）
        s = s.replaceAll("\n+$", "");

        if (s.isBlank()) {
            throw new IllegalArgumentException("压缩后上下文为空，拒绝输出");
        }

        Set<String> after = extractVariables(s);
        boolean contractOk = before.equals(after);
        int compressedTokens = estimateTokens(s);
        double reduction = rawTokens == 0 ? 0.0 : (rawTokens - compressedTokens) * 100.0 / rawTokens;
        return new Result(s, rawTokens, compressedTokens,
                Math.round(reduction * 100) / 100.0, before, contractOk, steps);
    }

    private static void flushRun(StringBuilder out, String line, int run) {
        if (line == null) {
            return;
        }
        out.append(line);
        if (run > 1) {
            out.append("  [x").append(run).append(']');
        }
        out.append('\n');
    }

    private static String rtrim(String s) {
        int end = s.length();
        while (end > 0 && (s.charAt(end - 1) == ' ' || s.charAt(end - 1) == '\t')) {
            end--;
        }
        return s.substring(0, end);
    }
}
