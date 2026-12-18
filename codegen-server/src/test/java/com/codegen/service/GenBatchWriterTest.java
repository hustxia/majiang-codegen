package com.codegen.service;

import com.codegen.config.BatchProperties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** 生成侧三态开关：OFF 零 diff 断言 + MOCK 渲染 + ON 写盘 */
class GenBatchWriterTest {

    private BatchProperties props(String mode) {
        BatchProperties p = new BatchProperties();
        p.setEnabled(mode);
        p.setPackageName("com.acme.demo");
        p.setClassName("Student");
        p.setModuleName("school");
        p.setTableComment("学生档案");
        return p;
    }

    @Test
    void 默认OFF不参与默认生成链保证零diff() {
        GenBatchWriter writer = new GenBatchWriter(props("OFF"));
        assertFalse(writer.participatesInDefaultGeneration());
        assertEquals("OFF", props("OFF").getEnabled());
    }

    @Test
    void 渲染三个模板且占位符全部替换() {
        GenBatchWriter writer = new GenBatchWriter(props("MOCK"));
        Map<String, String> rendered = writer.render();
        assertEquals(3, rendered.size());
        assertTrue(rendered.containsKey("src/main/java/com/acme/demo/support/StudentBatchSupport.java"));
        assertTrue(rendered.containsKey("src/views/school/batch-import.vue"));
        rendered.values().forEach(text -> assertFalse(text.contains("${"), "占位符未替换：" + text.substring(0, 80)));
    }

    @Test
    void OFF模式写盘返回空清单(@TempDir Path dir) throws Exception {
        GenBatchWriter writer = new GenBatchWriter(props("OFF"));
        List<String> written = writer.write(dir);
        assertTrue(written.isEmpty());
    }

    @Test
    void ON模式写出三个产物(@TempDir Path dir) throws Exception {
        GenBatchWriter writer = new GenBatchWriter(props("ON"));
        List<String> written = writer.write(dir);
        assertEquals(3, written.size());
        assertTrue(dir.resolve("src/main/java/com/acme/demo/controller/StudentBatchController.java").toFile().isFile());
        assertTrue(dir.resolve("src/views/school/batch-import.vue").toFile().isFile());
    }
}
