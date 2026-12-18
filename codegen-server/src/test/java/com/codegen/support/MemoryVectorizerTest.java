package com.codegen.support;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** V9.32 本地向量化：中文 bigram / 英文 token / 停用词 / 余弦边界。 */
class MemoryVectorizerTest {

    private final MemoryVectorizer vectorizer = new MemoryVectorizer();

    @Test
    @DisplayName("中文 bigram 切分：金额按分 → 金额/额按/按分")
    void chineseBigram() {
        Map<String, Integer> vec = vectorizer.vectorize("金额按分");
        assertEquals(1, vec.get("金额"));
        assertEquals(1, vec.get("额按"));
        assertEquals(1, vec.get("按分"));
        assertEquals(3, vec.size());
    }

    @Test
    @DisplayName("英文数字 token 小写化，单字符词被过滤")
    void englishTokens() {
        Map<String, Integer> vec = vectorizer.vectorize("Java21 bigint Q002 A");
        assertEquals(1, vec.get("java21"));
        assertEquals(1, vec.get("bigint"));
        assertEquals(1, vec.get("q002"));
        assertFalse(vec.containsKey("a"));
    }

    @Test
    @DisplayName("空输入与停用词：向量为空、余弦为 0")
    void emptyInput() {
        assertTrue(vectorizer.vectorize(null).isEmpty());
        assertTrue(vectorizer.vectorize("").isEmpty());
        assertEquals(0d, vectorizer.cosine(Map.of(), Map.of("金额", 1)));
        assertEquals(0d, vectorizer.cosine(Map.of("金额", 1), Map.of()));
    }

    @Test
    @DisplayName("相同文本余弦为 1，无关文本为 0")
    void cosineExtremes() {
        Map<String, Integer> a = vectorizer.vectorize("金额字段一律按分存储");
        assertEquals(1d, vectorizer.cosine(a, a), 1e-9);
        assertEquals(0d, vectorizer.cosine(a, vectorizer.vectorize("菜单路径规则")));
    }

    @Test
    @DisplayName("相关文本余弦大于无关文本")
    void relatedGreaterThanUnrelated() {
        Map<String, Integer> query = vectorizer.vectorize("金额字段怎么存");
        double related = vectorizer.cosine(query, vectorizer.vectorize("金额字段一律按分存储"));
        double unrelated = vectorizer.cosine(query, vectorizer.vectorize("菜单路径命名规则"));
        assertTrue(related > unrelated, "related=" + related + " unrelated=" + unrelated);
    }
}
