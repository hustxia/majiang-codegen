package com.codegen.service;

import com.codegen.vo.DictDetectItemVO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * V9.28 三处写盘组件：内容渲染是纯函数，不需要 Spring / 磁盘即可断言。
 */
class PolishArtifactWriterTest {

    private List<DictDetectItemVO.Option> options() {
        return List.of(
                new DictDetectItemVO.Option("待付款", "0", 0),
                new DictDetectItemVO.Option("已付款", "1", 1),
                new DictDetectItemVO.Option("已取消", "2,3", 2)); // 值含特殊字符，验证转义
    }

    @Test
    @DisplayName("enumClassName：系统_表_列 → 大驼峰 + Enum 后缀")
    void enumClassName() {
        assertEquals("CmCmEventEventTypeEnum", PolishArtifactWriter.enumClassName("cm_cm_event_event_type"));
        assertEquals("PolishEnum", PolishArtifactWriter.enumClassName(""));
        assertEquals("_2StatusEnum", PolishArtifactWriter.enumClassName("2_status"));
    }

    @Test
    @DisplayName("enumConstName：值转合法 Java 标识符并加序号，保证唯一")
    void enumConstName() {
        // 纯数字值加 V_ 前缀避免以数字开头；序号后缀保证唯一
        assertEquals("V_0_0", PolishArtifactWriter.enumConstName("0", 0));
        assertEquals("V_1_1", PolishArtifactWriter.enumConstName("1", 1));
        assertEquals("A_B_2", PolishArtifactWriter.enumConstName("a-b", 2));
        assertEquals("V__3", PolishArtifactWriter.enumConstName("", 3));
    }

    @Test
    @DisplayName("renderEnum：生成可编译的枚举，含 value/label/of 与转义")
    void renderEnum() {
        String src = PolishArtifactWriter.renderEnum(
                "com.demo", "OrderStatusEnum", "cm_order_status", "订单状态", options());
        assertTrue(src.startsWith("package com.demo.enums;"));
        assertTrue(src.contains("public enum OrderStatusEnum {"));
        assertTrue(src.contains("V_0_0("));
        assertTrue(src.contains("\"2,3\", \"已取消\""));
        assertTrue(src.contains("private final String value;"));
        assertTrue(src.contains("public static OrderStatusEnum of(String value)"));
        // 大括号配平（粗略）
        assertEquals(count(src, '{'), count(src, '}'));
    }

    @Test
    @DisplayName("renderJson：生成静态字典 JSON，特殊字符转义")
    void renderJson() {
        String json = PolishArtifactWriter.renderJson(options());
        assertTrue(json.startsWith("["));
        assertTrue(json.trim().endsWith("]"));
        assertTrue(json.contains("\"value\": \"0\""));
        assertTrue(json.contains("\"label\": \"已取消\""));
        assertTrue(json.contains("\"sort\": 2"));
        // 三个对象
        assertEquals(3, count(json, '{'));
        assertEquals(3, count(json, '}'));
    }

    @Test
    @DisplayName("renderEnum：空选项列表不产生语法破损")
    void renderEnumEmpty() {
        String src = PolishArtifactWriter.renderEnum(
                "com.demo", "EmptyEnum", "x_empty", "空", List.of());
        assertTrue(src.contains("public enum EmptyEnum {"));
        assertTrue(src.contains(";\n"));
        assertEquals(count(src, '{'), count(src, '}'));
    }

    @Test
    @DisplayName("escapeJava：反斜杠/双引号/换行转义")
    void escapeJavaIndirectly() {
        String src = PolishArtifactWriter.renderJson(List.of(
                new DictDetectItemVO.Option("a\\b\"c\nd", "v", 0)));
        assertTrue(src.contains("a\\\\b\\\"c\\nd"));
        assertFalse(src.contains("a\\b\"c\nd"));
    }

    private static int count(String s, char c) {
        int n = 0;
        for (int i = 0; i < s.length(); i++) {
            if (s.charAt(i) == c) n++;
        }
        return n;
    }
}
