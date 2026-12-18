package com.codegen.service.impl;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * V10.5 隔离式多 Agent 编排的纯执行内核（无 Spring、无 DB，便于单测）：
 *
 * <ul>
 *   <li>{@link #runIsolated}：4 个 Writer 并行，各写各的 worktree 目录（物理隔离，互不可见）；</li>
 *   <li>{@link #runShared}：开关 OFF 的旧路径——同一目录直写（写前做一次路径归属预检，冲突先写者胜）；</li>
 *   <li>{@link #merge}：单点收口——主流程单线程按 Writer 顺序 + 路径字典序合并，跨 Writer 同路径记冲突并跳过；</li>
 *   <li>{@link #compareTrees}：两棵产物树逐文件 SHA-256 对比，用于「开关 OFF 与隔离收口零 diff」契约。</li>
 * </ul>
 *
 * <p>Writer 本身仍是纯函数字符串工厂（{@link ScaffoldOpsWriter} / {@link ScaffoldObservabilityWriter} /
 * {@link ScaffoldFeignWriter} / {@link ScaffoldFrontendWriter}），本类只负责「写到哪、怎么合」。
 */
final class AgentOrchestrator {

    private AgentOrchestrator() {
    }

    /** 渲染参数（同一组参数 SHARED 与 ISOLATED 产出必须逐字节一致） */
    record RenderParams(String project, String pkg, String appName, String themeColor,
                        int serverPort, int webPort, boolean micro, boolean chartEnabled, String gwPrefix) {

        RenderParams {
            project = blankTo(project, "demo");
            pkg = blankTo(pkg, "com.demo");
            appName = blankTo(appName, "Demo");
            themeColor = blankTo(themeColor, "#409EFF");
            gwPrefix = blankTo(gwPrefix, "/api");
            serverPort = serverPort > 0 ? serverPort : 8080;
            webPort = webPort > 0 ? webPort : 5173;
        }
    }

    /** 单个 Writer 任务结果 */
    record WriterTask(String code, String status, String dir, int fileCount, String digest,
                      long durationMs, List<String> violations, String errorMsg) {
    }

    /** 单点收口结果 */
    record MergeOutcome(int merged, int conflicts, List<String> conflictPaths, String digest,
                        Map<String, Integer> conflictsByWriter) {
    }

    /** 两棵产物树的对比结果 */
    record TreeDiff(boolean same, int filesA, int filesB, String digestA, String digestB,
                    List<String> mismatches) {
    }

    // ------------------------------------------------------------------ render

    /** 纯渲染：按 Writer 编码调用对应纯函数工厂，返回 相对路径 → 内容（保持插入顺序） */
    static LinkedHashMap<String, String> render(AgentWriterCatalog.WriterSpec spec, RenderParams p) {
        String pkg = p.pkg();
        String pkgPath = pkg.replace('.', '/');
        String obsDir = "backend/src/main/java/" + pkgPath + "/observability/";
        String cloudDir = "backend/src/main/java/" + pkgPath + "/";
        LinkedHashMap<String, String> out = new LinkedHashMap<>();
        switch (spec.code()) {
            case "W_OPS" -> {
                out.put("ops/Dockerfile", ScaffoldOpsWriter.dockerfileText());
                out.put("ops/.dockerignore", ScaffoldOpsWriter.dockerignoreText());
                out.put("ops/docker-compose.yml", ScaffoldOpsWriter.dockerComposeYml(p.project(), p.serverPort(), p.micro()));
                out.put("ops/ci/github-actions.yml", ScaffoldOpsWriter.ciGithubActionsText());
                out.put("ops/ci/Jenkinsfile", ScaffoldOpsWriter.jenkinsfileText());
            }
            case "W_OBS" -> {
                out.put(obsDir + "TracingConfig.java", ScaffoldObservabilityWriter.tracingConfigJava(pkg));
                out.put(obsDir + "TaskDecoratorConfig.java", ScaffoldObservabilityWriter.taskDecoratorJava(pkg));
                out.put(obsDir + "MqTraceSupport.java", ScaffoldObservabilityWriter.mqTraceSupportJava(pkg));
                out.put(obsDir + "FeignTraceInterceptor.java", ScaffoldObservabilityWriter.feignTraceInterceptorJava(pkg));
            }
            case "W_CLOUD" -> {
                String stem = p.project();
                out.put(cloudDir + "feign/SampleClient.java", ScaffoldFeignWriter.feignClientJava(pkg, stem, "sample", "Sample"));
                out.put(cloudDir + "feign/SampleClientFallback.java", ScaffoldFeignWriter.feignFallbackJava(pkg, stem, "sample", "Sample"));
                out.put(cloudDir + "feign/FeignTimeoutConfig.java", ScaffoldFeignWriter.feignTimeoutConfigJava(pkg));
                out.put(cloudDir + "gateway/GatewayAuthFilter.java", ScaffoldFeignWriter.gatewayAuthFilterJava(pkg));
                out.put(cloudDir + "common/context/UserContextHeader.java", ScaffoldFeignWriter.userContextHeaderJava(pkg));
            }
            case "W_FRONT" -> {
                out.put("frontend/login.vue", ScaffoldFrontendWriter.frontendLoginVue(p.appName(), "/logo.svg", p.themeColor()));
                out.put("frontend/request.js", ScaffoldFrontendWriter.frontendRequestJs());
                out.put("frontend/router.js", ScaffoldFrontendWriter.frontendRouterJs(true, p.chartEnabled()));
                out.put("frontend/store.js", ScaffoldFrontendWriter.frontendStoreJs());
                out.put("frontend/vite.config.js", ScaffoldFrontendWriter.frontendViteConfig(p.webPort(), p.serverPort(), p.gwPrefix(), false));
            }
            default -> throw new IllegalArgumentException("未知 Writer 编码：" + spec.code());
        }
        return out;
    }

    // ------------------------------------------------------------------ isolated

    /**
     * 隔离式并行：每个 Writer 各占一个独立 worktree 目录（{runDir}/wt-{code}），互不共享句柄。
     * 写前逐路径做域校验：域外或越界路径不写盘，记 violations，任务置 FAILED（fail-closed）。
     */
    static List<WriterTask> runIsolated(List<AgentWriterCatalog.WriterSpec> specs, RenderParams p, Path runDir) {
        ExecutorService pool = Executors.newFixedThreadPool(Math.max(1, specs.size()), r -> {
            Thread t = new Thread(r, "v105-writer");
            t.setDaemon(true);
            return t;
        });
        try {
            List<Callable<WriterTask>> calls = new ArrayList<>();
            for (AgentWriterCatalog.WriterSpec spec : specs) {
                Path wtDir = runDir.resolve("wt-" + spec.code());
                calls.add(() -> writeInOwnDir(spec, p, wtDir));
            }
            return collectInOrder(pool.invokeAll(calls));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("隔离运行被中断", e);
        } finally {
            pool.shutdownNow();
        }
    }

    /** 在 Writer 自己的目录里完成 渲染 → 域校验 → 写盘 → 摘要；失败不抛出，转为 FAILED 任务 */
    private static WriterTask writeInOwnDir(AgentWriterCatalog.WriterSpec spec, RenderParams p, Path dir) {
        long t0 = System.nanoTime();
        try {
            LinkedHashMap<String, String> files = render(spec, p);
            List<String> domains = AgentWriterCatalog.resolveDomains(spec, p.pkg());
            List<String> allowed = new ArrayList<>();
            List<String> violations = new ArrayList<>();
            for (String rel : files.keySet()) {
                if (inDomain(rel, domains)) {
                    allowed.add(rel);
                } else {
                    violations.add(rel);
                }
            }
            Files.createDirectories(dir);
            TreeMap<String, String> manifest = new TreeMap<>();
            for (String rel : allowed) {
                writeFile(dir, rel, files.get(rel));
                manifest.put(rel, sha256(files.get(rel)));
            }
            long ms = (System.nanoTime() - t0) / 1_000_000;
            String digest = manifestDigest(manifest);
            if (!violations.isEmpty()) {
                return new WriterTask(spec.code(), "FAILED", dir.toString(), manifest.size(), digest, ms,
                        List.copyOf(violations), "越域路径被拒：" + String.join(", ", violations));
            }
            return new WriterTask(spec.code(), "DONE", dir.toString(), manifest.size(), digest, ms,
                    List.of(), "");
        } catch (Exception e) {
            long ms = (System.nanoTime() - t0) / 1_000_000;
            return new WriterTask(spec.code(), "FAILED", dir.toString(), 0, "", ms, List.of(),
                    e.getClass().getSimpleName() + ": " + e.getMessage());
        }
    }

    // ------------------------------------------------------------------ shared (开关 OFF)

    /**
     * 开关 OFF 的旧路径：同一目录直写。写前先按 Writer 顺序做一次路径归属预检
     * （等价于旧版「文件域约定」），跨 Writer 同路径记冲突、先写者胜，再并行写各自文件。
     */
    static List<WriterTask> runShared(List<AgentWriterCatalog.WriterSpec> specs, RenderParams p, Path mainDir) {
        // 写前归属预检（旧版「文件域约定」的显式化）：按 Writer 顺序，先写者胜；域外路径拒写
        Map<String, String> owner = new LinkedHashMap<>();
        Map<String, List<String>> violationsByWriter = new LinkedHashMap<>();
        Map<String, List<String>> acceptedByWriter = new LinkedHashMap<>();
        for (AgentWriterCatalog.WriterSpec spec : specs) {
            LinkedHashMap<String, String> files = render(spec, p);
            List<String> domains = AgentWriterCatalog.resolveDomains(spec, p.pkg());
            List<String> vios = new ArrayList<>();
            List<String> ok = new ArrayList<>();
            for (String rel : files.keySet()) {
                if (!inDomain(rel, domains)) {
                    vios.add(rel);
                } else if (owner.putIfAbsent(rel, spec.code()) == null) {
                    ok.add(rel);
                }
                // owner 已是别人 → 冲突落败，不写（共享模式冲突计数由 sharedConflictCount 给出）
            }
            acceptedByWriter.put(spec.code(), ok);
            violationsByWriter.put(spec.code(), vios);
        }

        ExecutorService pool = Executors.newFixedThreadPool(Math.max(1, specs.size()), r -> {
            Thread t = new Thread(r, "v105-writer-shared");
            t.setDaemon(true);
            return t;
        });
        try {
            List<Callable<WriterTask>> calls = new ArrayList<>();
            for (AgentWriterCatalog.WriterSpec spec : specs) {
                calls.add(() -> {
                    long t0 = System.nanoTime();
                    try {
                        LinkedHashMap<String, String> files = render(spec, p);
                        Files.createDirectories(mainDir);
                        TreeMap<String, String> manifest = new TreeMap<>();
                        List<String> vios = violationsByWriter.getOrDefault(spec.code(), List.of());
                        for (String rel : acceptedByWriter.getOrDefault(spec.code(), List.of())) {
                            writeFile(mainDir, rel, files.get(rel));
                            manifest.put(rel, sha256(files.get(rel)));
                        }
                        long ms = (System.nanoTime() - t0) / 1_000_000;
                        boolean failed = !vios.isEmpty();
                        return new WriterTask(spec.code(), failed ? "FAILED" : "DONE", mainDir.toString(),
                                manifest.size(), manifestDigest(manifest), ms, vios,
                                failed ? "越域路径被拒：" + String.join(", ", vios) : "");
                    } catch (Exception e) {
                        long ms = (System.nanoTime() - t0) / 1_000_000;
                        return new WriterTask(spec.code(), "FAILED", mainDir.toString(), 0, "", ms,
                                List.of(), e.getClass().getSimpleName() + ": " + e.getMessage());
                    }
                });
            }
            return collectInOrder(pool.invokeAll(calls));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("共享模式运行被中断", e);
        } finally {
            pool.shutdownNow();
        }
    }

    /** SHARED 模式跨 Writer 同路径冲突数（= 所有 Writer 渲染路径数 − 去重路径数） */
    static int sharedConflictCount(List<AgentWriterCatalog.WriterSpec> specs, RenderParams p) {
        Map<String, String> owner = new LinkedHashMap<>();
        int conflicts = 0;
        for (AgentWriterCatalog.WriterSpec spec : specs) {
            for (String rel : render(spec, p).keySet()) {
                if (owner.putIfAbsent(rel, spec.code()) != null) {
                    conflicts++;
                }
            }
        }
        return conflicts;
    }

    // ------------------------------------------------------------------ merge (单点收口)

    /**
     * 单点收口：只有主流程这一处做合并。按 Writer 目录顺序 + 路径字典序串行落主目录；
     * 跨 Writer 同路径 → 记冲突并跳过后者（不覆盖先写者）。任一 worktree 含越界路径直接跳过。
     */
    static MergeOutcome merge(List<AgentWriterCatalog.WriterSpec> specs, List<WriterTask> tasks, Path mainDir,
                              String pkg) {
        Map<String, WriterTask> taskByCode = new LinkedHashMap<>();
        for (WriterTask t : tasks) {
            taskByCode.put(t.code(), t);
        }
        Map<String, String> claimedBy = new LinkedHashMap<>();
        Map<String, Integer> conflictsByWriter = new LinkedHashMap<>();
        List<String> conflictPaths = new ArrayList<>();
        TreeMap<String, String> manifest = new TreeMap<>();
        int merged = 0;
        int conflicts = 0;
        try {
            Files.createDirectories(mainDir);
            for (AgentWriterCatalog.WriterSpec spec : specs) {
                WriterTask t = taskByCode.get(spec.code());
                if (t == null || !"DONE".equals(t.status())) {
                    continue;
                }
                Path wt = Path.of(t.dir()).toAbsolutePath().normalize();
                if (!Files.isDirectory(wt)) {
                    continue;
                }
                List<String> domains = AgentWriterCatalog.resolveDomains(spec, pkg);
                for (String rel : listFiles(wt).keySet()) {
                    if (!inDomain(rel, domains)) {
                        // 理论上不会到这里（写盘前已校验），双保险
                        continue;
                    }
                    String prior = claimedBy.putIfAbsent(rel, spec.code());
                    if (prior != null) {
                        conflicts++;
                        conflictPaths.add(rel + " (" + prior + " ↔ " + spec.code() + ")");
                        conflictsByWriter.merge(spec.code(), 1, Integer::sum);
                        continue;
                    }
                    byte[] bytes = Files.readAllBytes(wt.resolve(rel));
                    writeBytes(mainDir, rel, bytes);
                    manifest.put(rel, sha256(bytes));
                    merged++;
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException("单点收口失败", e);
        }
        return new MergeOutcome(merged, conflicts, conflictPaths, manifestDigest(manifest), conflictsByWriter);
    }

    // ------------------------------------------------------------------ zero diff

    /** 递归对比两棵产物树：相对路径集合 + 每文件 SHA-256，全等 → ZERO_DIFF */
    static TreeDiff compareTrees(Path dirA, Path dirB) {
        try {
            Map<String, String> a = treeManifest(dirA);
            Map<String, String> b = treeManifest(dirB);
            List<String> mismatches = new ArrayList<>();
            for (Map.Entry<String, String> e : a.entrySet()) {
                String other = b.get(e.getKey());
                if (other == null) {
                    mismatches.add("ONLY_IN_SHARED: " + e.getKey());
                } else if (!other.equals(e.getValue())) {
                    mismatches.add("CONTENT_DIFF: " + e.getKey());
                }
            }
            for (String k : b.keySet()) {
                if (!a.containsKey(k)) {
                    mismatches.add("ONLY_IN_ISOLATED: " + k);
                }
            }
            Collections.sort(mismatches);
            return new TreeDiff(mismatches.isEmpty(), a.size(), b.size(), manifestDigest(a), manifestDigest(b),
                    mismatches);
        } catch (IOException e) {
            throw new UncheckedIOException("产物树对比失败", e);
        }
    }

    /** 目录树清单：相对路径 → sha256（只收普通文件） */
    static TreeMap<String, String> treeManifest(Path dir) throws IOException {
        TreeMap<String, String> out = new TreeMap<>();
        if (dir == null || !Files.isDirectory(dir)) {
            return out;
        }
        for (Map.Entry<String, Path> e : listFiles(dir).entrySet()) {
            out.put(e.getKey(), sha256(Files.readAllBytes(e.getValue())));
        }
        return out;
    }

    /** 列出目录下所有普通文件：相对路径(统一 /) → 绝对路径，按路径排序 */
    private static TreeMap<String, Path> listFiles(Path root) throws IOException {
        TreeMap<String, Path> out = new TreeMap<>();
        Path base = root.toAbsolutePath().normalize();
        try (var stream = Files.walk(base)) {
            stream.filter(Files::isRegularFile).forEach(f -> {
                String rel = base.relativize(f).toString().replace('\\', '/');
                out.put(rel, f);
            });
        }
        return out;
    }

    // ------------------------------------------------------------------ helpers

    /** 域判定：已规范化的相对路径（不含 ..、不以 / 开头）须以该 Writer 任一域前缀开头 */
    static boolean inDomain(String rel, List<String> domains) {
        if (rel == null || rel.isBlank() || rel.startsWith("/") || rel.contains("\\")) {
            return false;
        }
        for (String seg : rel.split("/")) {
            if ("..".equals(seg)) {
                return false;
            }
        }
        for (String d : domains) {
            if (rel.startsWith(d)) {
                return true;
            }
        }
        return false;
    }

    private static void writeFile(Path root, String rel, String content) throws IOException {
        writeBytes(root, rel, content.getBytes(StandardCharsets.UTF_8));
    }

    private static void writeBytes(Path root, String rel, byte[] bytes) throws IOException {
        Path base = root.toAbsolutePath().normalize();
        Path file = base.resolve(rel).normalize();
        if (!file.startsWith(base) || file.equals(base)) {
            throw new IOException("非法目标路径：" + rel);
        }
        Files.createDirectories(file.getParent());
        Files.write(file, bytes);
    }

    private static List<WriterTask> collectInOrder(List<Future<WriterTask>> futures) {
        List<WriterTask> out = new ArrayList<>();
        for (Future<WriterTask> f : futures) {
            try {
                out.add(f.get());
            } catch (Exception e) {
                out.add(new WriterTask("?", "FAILED", "", 0, "", 0, List.of(),
                        e.getClass().getSimpleName() + ": " + e.getMessage()));
            }
        }
        return out;
    }

    static String sha256(String text) {
        return sha256(text.getBytes(StandardCharsets.UTF_8));
    }

    static String sha256(byte[] bytes) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(bytes));
        } catch (Exception e) {
            throw new IllegalStateException("SHA-256 不可用", e);
        }
    }

    /** 清单摘要：按相对路径字典序 "路径\0sha256\n" 拼接后再 SHA-256 */
    static String manifestDigest(Map<String, String> manifest) {
        StringBuilder sb = new StringBuilder();
        new TreeMap<>(manifest).forEach((k, v) -> sb.append(k).append('\0').append(v).append('\n'));
        return sha256(sb.toString());
    }

    private static String blankTo(String v, String def) {
        return v == null || v.isBlank() ? def : v.trim();
    }
}
