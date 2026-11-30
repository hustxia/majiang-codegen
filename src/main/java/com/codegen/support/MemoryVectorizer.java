package com.codegen.support;

import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 本地确定性文本向量化与余弦相似度（V7.30 M3.1 / V9.32）。
 *
 * <p>中文按 2-gram 切分（「金额按分」→ 金额/额按/按分），英文与数字按连续 token 切分；
 * 权重为词频 TF，不引 IDF（项目内语料小，IDF 会放大噪声）。零外部依赖、结果可复现，
 * 便于单测与召回日志比对。
 */
@Component
public class MemoryVectorizer {

    private static final Pattern TOKEN = Pattern.compile("[a-z0-9]+");
    /** 常见虚词/停用词，不参与召回 */
    private static final Set<String> STOP_WORDS = Set.of(
            "的", "了", "和", "是", "在", "有", "与", "及", "或", "一个", "这个", "that", "the", "and", "for");

    /**
     * 文本转 TF 向量。
     *
     * @param text 原文，允许 null
     * @return 词 → 出现次数（已去停用词）
     */
    public Map<String, Integer> vectorize(String text) {
        Map<String, Integer> vec = new HashMap<>();
        if (!StringUtils.hasText(text)) return vec;
        String lower = text.toLowerCase();
        Matcher m = TOKEN.matcher(lower);
        while (m.find()) {
            String token = m.group();
            if (token.length() >= 2 && !STOP_WORDS.contains(token)) {
                vec.merge(token, 1, Integer::sum);
            }
        }
        // 中文 2-gram：只取 CJK 连续段，避免标点跨段误切
        Matcher cjk = Pattern.compile("[\\u4e00-\\u9fa5]{2,}").matcher(lower);
        while (cjk.find()) {
            String segment = cjk.group();
            for (int i = 0; i + 1 < segment.length(); i++) {
                String gram = segment.substring(i, i + 2);
                if (!STOP_WORDS.contains(gram)) vec.merge(gram, 1, Integer::sum);
            }
        }
        return vec;
    }

    /**
     * 余弦相似度。任一向量为空返回 0。
     */
    public double cosine(Map<String, Integer> a, Map<String, Integer> b) {
        if (a == null || b == null || a.isEmpty() || b.isEmpty()) return 0d;
        // 遍历较小的 map，减少比较次数
        Map<String, Integer> small = a.size() <= b.size() ? a : b;
        Map<String, Integer> large = small == a ? b : a;
        double dot = 0d, normA = 0d, normB = 0d;
        for (Map.Entry<String, Integer> e : a.entrySet()) normA += (double) e.getValue() * e.getValue();
        for (Map.Entry<String, Integer> e : b.entrySet()) normB += (double) e.getValue() * e.getValue();
        for (Map.Entry<String, Integer> e : small.entrySet()) {
            Integer v = large.get(e.getKey());
            if (v != null) dot += (double) e.getValue() * v;
        }
        if (normA <= 0 || normB <= 0) return 0d;
        return dot / Math.sqrt(normA * normB);
    }

    /** 供单测/调试：返回参与计算的词集合 */
    public Set<String> tokens(String text) {
        return new HashSet<>(vectorize(text).keySet());
    }
}
