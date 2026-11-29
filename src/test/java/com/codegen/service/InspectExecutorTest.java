package com.codegen.service;

import com.codegen.service.impl.ImageDiffUtil;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/** V9.29 巡检执行器：JSON 解析（四类错误全集）+ 视觉比对边界。 */
class InspectExecutorTest {

    private final InspectExecutor executor = new InspectExecutor();

    @SuppressWarnings("unchecked")
    private com.fasterxml.jackson.databind.JsonNode parse(String out) throws Exception {
        Method m = InspectExecutor.class.getDeclaredMethod("parseLastJson", String.class);
        m.setAccessible(true);
        return (com.fasterxml.jackson.databind.JsonNode) m.invoke(executor, out);
    }

    @Test
    @DisplayName("解析脚本输出：四类错误数组齐全，httpErrors 独立可读")
    void parseJsonAllFourArrays() throws Exception {
        String out = "{\n  \"title\": \"事件中心\",\n  \"screenshot\": \"D:/x/a.png\",\n"
                + "  \"consoleErrors\": [\"[error] x\"],\n  \"pageErrors\": [\"TypeError\"],\n"
                + "  \"failedRequests\": [\"net::ERR_FAILED\"],\n  \"httpErrors\": [\"404 /demo/report\"],\n"
                + "  \"emptyTable\": false,\n  \"ok\": false\n}";
        com.fasterxml.jackson.databind.JsonNode root = parse(out);
        assertNotNull(root);
        assertEquals("事件中心", root.path("title").asText());
        assertEquals(1, root.path("consoleErrors").size());
        assertEquals(1, root.path("pageErrors").size());
        assertEquals(1, root.path("failedRequests").size());
        assertEquals(1, root.path("httpErrors").size()); // ok 不含 httpErrors，必须单独读
        assertFalse(root.path("ok").asBoolean());
    }

    @Test
    @DisplayName("输出带日志噪声时取最后一个 JSON 对象")
    void parseWithNoise() throws Exception {
        String out = "[INFO] launching chrome\n{\"url\":\"http://x\",\"ok\":true,\"httpErrors\":[]}\n";
        com.fasterxml.jackson.databind.JsonNode root = parse(out);
        assertNotNull(root);
        assertTrue(root.path("ok").asBoolean());
    }

    @Test
    @DisplayName("输出非 JSON：返回 null（上层判脚本输出解析失败）")
    void parseInvalid() throws Exception {
        assertNull(parse("not a json at all"));
        assertNull(parse(""));
    }

    @Test
    @DisplayName("compare：基线不存在时 broken=false（BASELINE_MISSING 不误判崩坏）")
    void compareMissingBaseline() {
        InspectExecutor.VisualResult vr = executor.compare("whatever.png",
                Path.of("D:/definitely/not/exist_baseline_9f8e7d.png"), new BigDecimal("0.15"));
        assertFalse(vr.broken);
        assertEquals(0, vr.diff.compareTo(BigDecimal.ZERO));
    }
}
