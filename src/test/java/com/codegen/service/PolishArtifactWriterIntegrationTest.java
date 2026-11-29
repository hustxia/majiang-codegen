package com.codegen.service;

import com.codegen.config.GenOutputProperties;
import com.codegen.entity.GenPolishCandidate;
import com.codegen.entity.GenTableColumn;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * V9.28 三处写盘端到端集成测试：真实 H2 + 真实文件落盘。
 *
 * <p>验证「本期打通」的核心承诺：apply 触发后，数据字典表、后端枚举类、前端字典 JSON
 * 三处都有真实产物，而不是硬编码的 ok=true。用 @TempDir 隔离写盘，不污染仓库。
 */
@SpringBootTest
@ActiveProfiles("h2")
class PolishArtifactWriterIntegrationTest {

    private static final long TABLE_ID = 99001L;
    private static final long COLUMN_ID = 99002L;
    private static final long PROJECT_ID = 1L;
    private static final String DICT_CODE = "default_cm_verify_order_status";

    @Autowired private PolishArtifactWriter writer;
    @Autowired private JdbcTemplate jdbcTemplate;
    @Autowired private GenOutputProperties outputProperties;

    @TempDir Path tempDir;
    private Path backendRoot;
    private Path frontendRoot;
    private String origBackendRoot;
    private String origFrontendRoot;

    @BeforeEach
    void setUp() {
        // 覆盖输出根目录到临时目录，避免写到 ../codegen-demo-target
        origBackendRoot = outputProperties.getBackendRoot();
        origFrontendRoot = outputProperties.getFrontendRoot();
        backendRoot = tempDir.resolve("backend");
        frontendRoot = tempDir.resolve("frontend");
        outputProperties.setBackendRoot(backendRoot.toString());
        outputProperties.setFrontendRoot(frontendRoot.toString());
        outputProperties.setFrontendPath("demo-web");

        // 清掉上次可能残留的数据（H2 mem 库跨测试类共享）
        jdbcTemplate.update("DELETE FROM gen_polish_sync_log WHERE column_id = ?", COLUMN_ID);
        jdbcTemplate.update("DELETE FROM gen_polish_candidate WHERE column_id = ?", COLUMN_ID);
        jdbcTemplate.update("DELETE FROM sys_dict_data WHERE dict_code = ?", DICT_CODE);
        jdbcTemplate.update("DELETE FROM sys_dict_type WHERE dict_code = ?", DICT_CODE);
        jdbcTemplate.update("DELETE FROM gen_table_column WHERE id = ?", COLUMN_ID);
        jdbcTemplate.update("DELETE FROM gen_table WHERE id = ?", TABLE_ID);

        // 造一张表 + 一个 enum 列（走 DictDetectService 的 enum 来源）
        // 表级显式写 backend_root/backend_path/frontend_root（四级回落中表级最优先），
        // 避免 ProjectBootstrap 给 default project 补的路径抢先，保证写盘落在 @TempDir。
        jdbcTemplate.update("INSERT INTO gen_table(id, table_name, table_comment, class_name, project_id, package_name, "
                        + "backend_root, backend_path, frontend_root) VALUES(?, ?, ?, ?, ?, ?, ?, ?, ?)",
                TABLE_ID, "cm_verify_order", "验证订单", "CmVerifyOrder", PROJECT_ID, "com.demo",
                backendRoot.toString(), "demo-server/src/main/java/com/demo", frontendRoot.toString());
        jdbcTemplate.update("INSERT INTO gen_table_column(id, table_id, column_name, column_comment, column_type, "
                        + "java_field, java_type, html_type) VALUES(?, ?, ?, ?, ?, ?, ?, ?)",
                COLUMN_ID, TABLE_ID, "status", "订单状态:待付款0,已付款1,已取消2",
                "enum('0','1','2')", "status", "String", "select");
    }

    @AfterEach
    void tearDown() {
        outputProperties.setBackendRoot(origBackendRoot);
        outputProperties.setFrontendRoot(origFrontendRoot);
    }

    @Test
    @DisplayName("三处同步：字典表 + 后端枚举类 + 前端字典 JSON 全部真实落盘")
    void threePlacesWrittenForReal() throws IOException {
        GenPolishCandidate c = new GenPolishCandidate();
        c.setId(99003L);
        c.setProjectId(PROJECT_ID);
        c.setColumnId(COLUMN_ID);
        c.setTableName("cm_verify_order");
        c.setColumnName("status");
        c.setTargetKind(GenPolishCandidate.KIND_ENUM);
        c.setCandidate(DICT_CODE);
        c.setConfidence(new java.math.BigDecimal("0.95"));
        c.setSource("AUTO");
        c.setStatus(GenPolishCandidate.STATUS_PENDING);

        GenTableColumn col = new GenTableColumn();
        col.setId(COLUMN_ID);
        col.setTableId(TABLE_ID);
        col.setColumnName("status");
        col.setColumnComment("订单状态:待付款0,已付款1,已取消2");
        col.setColumnType("enum('0','1','2')");

        PolishArtifactWriter.WriteResult result = writer.write(c, col);

        assertTrue(result.allOk(), "三处都应成功: " + result.getError());
        assertTrue(result.isDictOk());
        assertTrue(result.isBackendOk());
        assertTrue(result.isFrontendOk());

        // ① 数据字典表：类型 + 3 条选项
        Integer typeCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM sys_dict_type WHERE dict_code = ?", Integer.class, DICT_CODE);
        assertEquals(1, typeCount, "应建 1 条字典类型");
        Integer dataCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM sys_dict_data WHERE dict_code = ?", Integer.class, DICT_CODE);
        assertTrue(dataCount >= 3, "应至少 3 条字典选项，实际 " + dataCount);

        // ② 后端枚举类：文件存在且含关键内容
        Path enumFile = backendRoot.resolve("demo-server/src/main/java/com/demo/enums/DefaultCmVerifyOrderStatusEnum.java");
        assertTrue(Files.exists(enumFile), "枚举类文件应落盘: " + enumFile);
        String enumSrc = Files.readString(enumFile, StandardCharsets.UTF_8);
        assertTrue(enumSrc.contains("package com.demo.enums;"));
        assertTrue(enumSrc.contains("public enum DefaultCmVerifyOrderStatusEnum"));
        assertTrue(enumSrc.contains("public static DefaultCmVerifyOrderStatusEnum of(String value)"));

        // ③ 前端字典 JSON：文件存在且含选项
        Path jsonFile = frontendRoot.resolve("demo-web/src/dict/" + DICT_CODE + ".json");
        assertTrue(Files.exists(jsonFile), "字典 JSON 应落盘: " + jsonFile);
        String json = Files.readString(jsonFile, StandardCharsets.UTF_8);
        assertTrue(json.contains("\"value\""));
        assertTrue(json.contains("\"label\""));
        assertTrue(json.trim().startsWith("[") && json.trim().endsWith("]"));

        // 幂等：再写一次，字典数据不重复
        writer.write(c, col);
        Integer dataCount2 = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM sys_dict_data WHERE dict_code = ?", Integer.class, DICT_CODE);
        assertEquals(dataCount, dataCount2, "重复写盘不应产生重复字典项");

        assertFalse(result.getError().contains("失败"));
    }
}
