package com.codegen.service.impl;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * V10.5 隔离式多 Agent 编排契约测试：
 * ① 4 Writer 文件域两两不重叠；② 并行隔离写盘 0 冲突；③ 单点收口产物 = 各 worktree 并集；
 * ④ 开关 OFF 直写与隔离收口逐字节零 diff；⑤ 越域被拒；⑥ 收口冲突检测。
 */
class AgentOrchestratorTest {

    private static final AgentOrchestrator.RenderParams PARAMS = new AgentOrchestrator.RenderParams(
            "demo", "com.demo", "Demo", null, 8080, 5173, true, true, "/api");

    @Test
    @DisplayName("文件域：4 Writer 两两不互为前缀，渲染产物 100% 落在各自域内")
    void 文件域两两不重叠() {
        assertEquals(4, AgentWriterCatalog.WRITERS.size());
        assertEquals(0, AgentWriterCatalog.overlapPairs("com.demo"));
        for (AgentWriterCatalog.WriterSpec s : AgentWriterCatalog.WRITERS) {
            List<String> domains = AgentWriterCatalog.resolveDomains(s, "com.demo");
            Map<String, String> files = AgentOrchestrator.render(s, PARAMS);
            assertFalse(files.isEmpty(), s.code() + " 应产出文件");
            for (String rel : files.keySet()) {
                assertTrue(AgentOrchestrator.inDomain(rel, domains), s.code() + " 越域输出：" + rel);
            }
        }
    }

    @Test
    @DisplayName("并行隔离：4 Writer 各写各的 worktree，0 文件互改、0 越界")
    void 并行隔离零冲突(@TempDir Path tmp) throws Exception {
        Path runDir = tmp.resolve("run1");
        List<AgentOrchestrator.WriterTask> tasks = AgentOrchestrator.runIsolated(AgentWriterCatalog.WRITERS, PARAMS, runDir);
        assertEquals(4, tasks.size());
        Set<String> dirs = new HashSet<>();
        Set<String> allPaths = new HashSet<>();
        int total = 0;
        for (AgentOrchestrator.WriterTask t : tasks) {
            assertEquals("DONE", t.status(), t.code() + " 应成功：" + t.errorMsg());
            assertTrue(t.violations().isEmpty());
            assertEquals("wt-" + t.code(), Path.of(t.dir()).getFileName().toString(), "每个 Writer 独占一个 worktree");
            assertTrue(dirs.add(Path.of(t.dir()).toAbsolutePath().toString()), "worktree 目录不得复用");
            assertFalse(t.digest().isBlank());
            Map<String, String> files = AgentOrchestrator.treeManifest(Path.of(t.dir()));
            assertEquals(t.fileCount(), files.size());
            total += files.size();
            for (String rel : files.keySet()) {
                assertTrue(allPaths.add(rel), "跨 Writer 路径重复：" + rel);
            }
        }
        assertEquals(19, total, "4 Writer 共 5+4+5+5=19 文件");
        // 未收口前主目录不应存在（隔离写盘不直接落主目录）
        assertFalse(Files.exists(runDir.resolve("main")));
    }

    @Test
    @DisplayName("单点收口：合并数 = 各 worktree 并集，冲突 0，树摘要 = 各 Writer 清单并集摘要")
    void 单点收口零冲突(@TempDir Path tmp) throws Exception {
        Path runDir = tmp.resolve("run2");
        Path mainDir = runDir.resolve("main");
        List<AgentOrchestrator.WriterTask> tasks = AgentOrchestrator.runIsolated(AgentWriterCatalog.WRITERS, PARAMS, runDir);
        AgentOrchestrator.MergeOutcome mo = AgentOrchestrator.merge(AgentWriterCatalog.WRITERS, tasks, mainDir, "com.demo");
        assertEquals(19, mo.merged());
        assertEquals(0, mo.conflicts());
        assertTrue(mo.conflictPaths().isEmpty());
        assertEquals(19, AgentOrchestrator.treeManifest(mainDir).size());
        // 收口后主目录清单 == 各 worktree 文件清单并集
        java.util.TreeMap<String, String> union = new java.util.TreeMap<>();
        for (AgentOrchestrator.WriterTask t : tasks) {
            union.putAll(AgentOrchestrator.treeManifest(Path.of(t.dir())));
        }
        assertEquals(AgentOrchestrator.manifestDigest(union), mo.digest(), "单点收口摘要应等于并集摘要");
    }

    @Test
    @DisplayName("零 diff：开关 OFF 直写 vs 隔离+收口，逐字节一致（19 文件）")
    void 开关OFF与隔离收口零diff(@TempDir Path tmp) throws Exception {
        Path shared = tmp.resolve("shared");
        Path runDir = tmp.resolve("iso");
        Path main = runDir.resolve("main");
        List<AgentOrchestrator.WriterTask> sharedTasks = AgentOrchestrator.runShared(AgentWriterCatalog.WRITERS, PARAMS, shared);
        List<AgentOrchestrator.WriterTask> isoTasks = AgentOrchestrator.runIsolated(AgentWriterCatalog.WRITERS, PARAMS, runDir);
        AgentOrchestrator.MergeOutcome mo = AgentOrchestrator.merge(AgentWriterCatalog.WRITERS, isoTasks, main, "com.demo");
        AgentOrchestrator.TreeDiff diff = AgentOrchestrator.compareTrees(shared, main);
        assertTrue(diff.same(), "零 diff 被破坏：" + diff.mismatches());
        assertEquals(19, diff.filesA());
        assertEquals(19, diff.filesB());
        assertEquals(diff.digestA(), diff.digestB());
        assertEquals(0, mo.conflicts());
        assertEquals(0, AgentOrchestrator.sharedConflictCount(AgentWriterCatalog.WRITERS, PARAMS));
        // SHARED 模式下各 Writer 均 DONE，且文件总数等于隔离并集
        for (AgentOrchestrator.WriterTask t : sharedTasks) {
            assertEquals("DONE", t.status(), t.code() + "：" + t.errorMsg());
        }
        assertEquals(19, sharedTasks.stream().mapToInt(AgentOrchestrator.WriterTask::fileCount).sum());
        // 篡改一个字节后必须被识别为 DIFF
        Path victim = shared.resolve("ops").resolve("Dockerfile");
        Files.writeString(victim, Files.readString(victim, StandardCharsets.UTF_8) + "\n# tamper\n", StandardCharsets.UTF_8);
        AgentOrchestrator.TreeDiff tampered = AgentOrchestrator.compareTrees(shared, main);
        assertFalse(tampered.same());
        assertEquals(1, tampered.mismatches().size());
        assertTrue(tampered.mismatches().get(0).startsWith("CONTENT_DIFF: ops/Dockerfile"));
    }

    @Test
    @DisplayName("越域拒绝（fail-closed）：域前缀与 Writer 不匹配时整任务 FAILED 且不写盘")
    void 越域路径被拒(@TempDir Path tmp) throws Exception {
        // W_OPS 的渲染结果在 ops/ 下，但把它的域改成 frontend/ → 5 条路径全部越域
        AgentWriterCatalog.WriterSpec wrong = new AgentWriterCatalog.WriterSpec(
                "W_OPS", "越域样例", "d", "frontend/", List.of("frontend/"));
        Path runDir = tmp.resolve("domain");
        List<AgentOrchestrator.WriterTask> tasks = AgentOrchestrator.runIsolated(List.of(wrong), PARAMS, runDir);
        AgentOrchestrator.WriterTask t = tasks.get(0);
        assertEquals("FAILED", t.status());
        assertEquals(5, t.violations().size());
        assertEquals(0, t.fileCount());
        assertTrue(t.errorMsg().contains("越域路径被拒"));
        Map<String, String> files = AgentOrchestrator.treeManifest(Path.of(t.dir()));
        assertTrue(files.isEmpty(), "越域任务不得写出任何文件");
    }

    @Test
    @DisplayName("收口冲突检测：两个 Writer 写同一路径 → 冲突计数 1、先写者胜、后者跳过")
    void 收口冲突检测(@TempDir Path tmp) throws Exception {
        Path a = tmp.resolve("wt-A");
        Path b = tmp.resolve("wt-B");
        Files.createDirectories(a.resolve("ops"));
        Files.createDirectories(b.resolve("ops"));
        Files.writeString(a.resolve("ops/Dockerfile"), "FROM a", StandardCharsets.UTF_8);
        Files.writeString(b.resolve("ops/Dockerfile"), "FROM b", StandardCharsets.UTF_8);
        Files.writeString(b.resolve("ops/extra.yml"), "x: 1", StandardCharsets.UTF_8);
        // 两组 spec 故意共享同一域前缀 ops/，模拟文件域切分失误后的重叠
        AgentWriterCatalog.WriterSpec s1 = new AgentWriterCatalog.WriterSpec("W_OPS", "A", "", "ops/", List.of("ops/"));
        AgentWriterCatalog.WriterSpec s2 = new AgentWriterCatalog.WriterSpec("W_FAKE", "B", "", "ops/", List.of("ops/"));
        List<AgentOrchestrator.WriterTask> tasks = List.of(
                new AgentOrchestrator.WriterTask("W_OPS", "DONE", a.toString(), 1, "", 1, List.of(), ""),
                new AgentOrchestrator.WriterTask("W_FAKE", "DONE", b.toString(), 2, "", 1, List.of(), ""));
        Path main = tmp.resolve("main");
        AgentOrchestrator.MergeOutcome mo = AgentOrchestrator.merge(List.of(s1, s2), tasks, main, "com.demo");
        assertEquals(1, mo.conflicts());
        assertEquals(2, mo.merged());
        assertEquals(1, mo.conflictsByWriter().get("W_FAKE"));
        assertEquals(List.of("ops/Dockerfile (W_OPS ↔ W_FAKE)"), mo.conflictPaths());
        assertEquals("FROM a", Files.readString(main.resolve("ops/Dockerfile"), StandardCharsets.UTF_8), "先写者胜");
        assertTrue(Files.exists(main.resolve("ops/extra.yml")));
    }

    @Test
    @DisplayName("路径安全：.. 越界 / 绝对路径 / 反斜杠一律不算域内")
    void 路径安全校验() {
        List<String> ops = List.of("ops/");
        assertTrue(AgentOrchestrator.inDomain("ops/Dockerfile", ops));
        assertFalse(AgentOrchestrator.inDomain("ops/../frontend/x.vue", ops));
        assertFalse(AgentOrchestrator.inDomain("/ops/Dockerfile", ops));
        assertFalse(AgentOrchestrator.inDomain("ops\\Dockerfile", ops));
        assertFalse(AgentOrchestrator.inDomain("", ops));
        assertFalse(AgentOrchestrator.inDomain(null, ops));
    }

    @Test
    @DisplayName("摘要稳定：同参数两次渲染的清单摘要完全一致（Writer 纯函数）")
    void 渲染摘要确定性(@TempDir Path tmp) {
        List<AgentOrchestrator.WriterTask> a = AgentOrchestrator.runIsolated(AgentWriterCatalog.WRITERS, PARAMS, tmp.resolve("a"));
        List<AgentOrchestrator.WriterTask> b = AgentOrchestrator.runIsolated(AgentWriterCatalog.WRITERS, PARAMS, tmp.resolve("b"));
        List<String> da = new ArrayList<>();
        List<String> db = new ArrayList<>();
        a.forEach(t -> da.add(t.code() + ":" + t.digest()));
        b.forEach(t -> db.add(t.code() + ":" + t.digest()));
        assertEquals(da, db);
    }
}
