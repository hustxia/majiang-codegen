package com.codegen.support;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** 批号唯一性：时间戳只管可读，唯一性靠序号 + UUID（坑库 mysql.md 判据） */
class BatchNoGeneratorTest {

    @Test
    void 同一秒生成一千个批号不重复() {
        Set<String> set = new HashSet<>();
        for (int i = 0; i < 1000; i++) {
            set.add(BatchNoGenerator.next());
        }
        assertEquals(1000, set.size());
    }

    @Test
    void 批号格式包含时间戳序号与UUID尾段() {
        String no = BatchNoGenerator.next();
        assertTrue(no.startsWith("B"));
        assertTrue(no.length() >= 1 + 14 + 4 + 8);
        assertTrue(no.matches("B\\d{18}[0-9A-F]{8}"));
    }
}
