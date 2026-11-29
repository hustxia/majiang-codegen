package com.codegen.service;

import com.codegen.service.impl.ImageDiffUtil;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * V9.29 验收巡检执行器：调用 CDP 脚本逐页巡检 + 视觉回归比对。
 *
 * <p>设计约定：
 * <ul>
 *   <li>复用 {@code scripts/inspect-page.mjs}（CDP 直连，无新增 npm 依赖），不新建浏览器依赖；</li>
 *   <li>脚本 stdout 为单个 JSON（四类错误数组 + 空表格 + 截图路径），退出码 0/1/2；</li>
 *   <li>{@code ok} 不含 httpErrors，故本类自行统计四类错误判失败（坑库 mysql.md）；</li>
 *   <li>{@code --path} 以独立 argv 传参，不经 shell，无 Git Bash 路径转换问题；</li>
 *   <li>视觉比对用 java.awt.image 采样像素差异率，阈值严格大于才判崩坏。</li>
 * </ul>
 */
@Component
public class InspectExecutor {

    private static final Logger log = LoggerFactory.getLogger(InspectExecutor.class);

    private final ObjectMapper mapper = new ObjectMapper();

    /** 巡检截图输出根目录（相对 serverRoot 或绝对） */
    @Value("${app.inspect.shot-root:inspect-shots}")
    private String shotRoot;

    /** node 可执行文件 */
    @Value("${app.inspect.node-bin:node}")
    private String nodeBin;

    /** 单页脚本超时秒 */
    @Value("${app.inspect.timeout-seconds:45}")
    private int timeoutSeconds;

    /** 页面等待毫秒 */
    @Value("${app.inspect.wait-ms:3500}")
    private int waitMs;

    /** 巡检结果：一页的原始观测 */
    public static class PageObservation {
        public String title = "";
        public String screenshotPath = "";
        public int consoleErr;
        public int pageErr;
        public int httpErr;
        public int failedReq;
        public boolean emptyTable;
        public int tableRows = -1;
        public int paginationTotal = -1;
        public int durationMs;
        public String consoleDetail = "";
        /** 脚本是否正常完成（环境错误时 false） */
        public boolean scriptOk;
        public String errorMsg = "";
    }

    /** 视觉比对结果 */
    public static class VisualResult {
        public BigDecimal diff = BigDecimal.ZERO;
        public boolean broken;
    }

    /** dryRun：返回将巡检的页面清单，不启动浏览器、不写盘 */
    public List<Map<String, String>> preview(List<Map<String, String>> pages) {
        return new ArrayList<>(pages);
    }

    /**
     * 真实巡检单页：启动 CDP 脚本，解析 JSON。
     *
     * @param baseUrl 被巡检工程 baseUrl
     * @param pagePath 页面路径（如 /demo/order）
     * @param token 登录 token（可空）
     * @param cookie cookie 名（可空）
     * @return 观测结果；scriptOk=false 表示环境错误（浏览器/超时），由上层判 ERROR
     */
    public PageObservation inspect(String baseUrl, String pagePath, String token, String cookie) {
        PageObservation obs = new PageObservation();
        String shot = resolveShotPath(baseUrl, pagePath);
        obs.screenshotPath = shot;

        List<String> cmd = new ArrayList<>();
        cmd.add(nodeBin);
        cmd.add(resolveScriptPath());
        cmd.add("--app"); cmd.add(baseUrl);
        cmd.add("--path"); cmd.add(pagePath);
        cmd.add("--out"); cmd.add(shot);
        cmd.add("--wait"); cmd.add(String.valueOf(waitMs));
        if (token != null && !token.isBlank() && cookie != null && !cookie.isBlank()) {
            cmd.add("--token"); cmd.add(token);
            cmd.add("--cookie"); cmd.add(cookie);
        }

        long start = System.currentTimeMillis();
        StringBuilder stdout = new StringBuilder();
        StringBuilder stderr = new StringBuilder();
        int exit = -1;
        Process process = null;
        try {
            ProcessBuilder pb = new ProcessBuilder(cmd);
            pb.redirectErrorStream(false);
            process = pb.start();
            // 分别读 stdout / stderr，避免输出缓冲互串
            Thread outThread = drain(process.getInputStream(), stdout);
            Thread errThread = drain(process.getErrorStream(), stderr);
            if (!process.waitFor(timeoutSeconds, TimeUnit.SECONDS)) {
                process.destroyForcibly();
                obs.errorMsg = "巡检脚本超时(" + timeoutSeconds + "s)";
                return obs;
            }
            outThread.join(2000);
            errThread.join(2000);
            exit = process.exitValue();
        } catch (Exception e) {
            obs.errorMsg = "巡检脚本启动失败: " + e.getMessage();
            log.warn("[验收巡检] 脚本启动失败: {}", e.getMessage());
            return obs;
        } finally {
            if (process != null && process.isAlive()) process.destroyForcibly();
        }
        obs.durationMs = (int) (System.currentTimeMillis() - start);

        if (exit == 2) {
            obs.errorMsg = "巡检脚本环境错误: " + stderr.toString().trim();
            return obs;
        }

        JsonNode root = parseLastJson(stdout.toString());
        if (root == null) {
            obs.errorMsg = "巡检脚本输出解析失败(exit=" + exit + "): " + stderr.toString().trim();
            return obs;
        }
        obs.title = text(root, "title");
        String s = text(root, "screenshot");
        if (!s.isBlank()) obs.screenshotPath = s;
        obs.consoleErr = arrLen(root, "consoleErrors");
        obs.pageErr = arrLen(root, "pageErrors");
        obs.httpErr = arrLen(root, "httpErrors");
        obs.failedReq = arrLen(root, "failedRequests");
        obs.emptyTable = root.path("emptyTable").asBoolean(false);
        obs.tableRows = root.path("tableRows").asInt(-1);
        obs.paginationTotal = root.path("paginationTotal").asInt(-1);
        obs.consoleDetail = buildDetail(root);
        obs.scriptOk = true;
        return obs;
    }

    /**
     * 视觉回归比对：当前截图 vs 基线。
     *
     * @return diff=差异率(0~1)，broken=diff 严格大于阈值 且 基线存在
     */
    public VisualResult compare(String currentShot, Path baselinePath, BigDecimal threshold) {
        VisualResult vr = new VisualResult();
        if (baselinePath == null || !Files.isRegularFile(baselinePath) || currentShot == null) {
            vr.broken = false; // 基线缺失不判崩坏，由上层标 BASELINE_MISSING
            return vr;
        }
        Path cur = Paths.get(currentShot);
        if (!Files.isRegularFile(cur)) {
            vr.broken = false;
            return vr;
        }
        try {
            double d = ImageDiffUtil.diffRate(cur.toFile(), baselinePath.toFile());
            vr.diff = BigDecimal.valueOf(d).setScale(4, RoundingMode.HALF_UP);
            vr.broken = vr.diff.compareTo(threshold) > 0; // 严格大于
        } catch (Exception e) {
            log.warn("[验收巡检] 视觉比对失败: {}", e.getMessage());
            vr.broken = false;
        }
        return vr;
    }

    /** 计算 SHA-256（基线 image_hash），失败返回空串 */
    public String imageHash(Path path) {
        if (path == null || !Files.isRegularFile(path)) return "";
        try {
            return ImageDiffUtil.sha256(path.toFile());
        } catch (Exception e) {
            return "";
        }
    }

    // ---------- 内部工具 ----------

    private Thread drain(java.io.InputStream in, StringBuilder sink) {
        Thread t = new Thread(() -> {
            try (BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
                String line;
                while ((line = r.readLine()) != null) sink.append(line).append('\n');
            } catch (Exception ignored) { /* ignore */ }
        });
        t.setDaemon(true);
        t.start();
        return t;
    }

    /** 定位脚本：优先 serverRoot/scripts/inspect-page.mjs，退回工作目录 */
    private String resolveScriptPath() {
        Path p = Paths.get("scripts", "inspect-page.mjs").toAbsolutePath();
        if (Files.isRegularFile(p)) return p.toString();
        return "scripts/inspect-page.mjs";
    }

    /** 截图相对路径：inspect/{baseUrl端口或host}/{path 清洗}_{时间戳}.png */
    private String resolveShotPath(String baseUrl, String pagePath) {
        String slug = pagePath.replaceAll("[^A-Za-z0-9]+", "_").replaceAll("^_|_$", "");
        if (slug.isBlank()) slug = "index";
        String host = "site";
        try { host = new java.net.URL(baseUrl).getHost().replaceAll("[^A-Za-z0-9]", "_"); } catch (Exception ignored) { /* keep */ }
        String name = "inspect/" + host + "/" + slug + "_" + System.currentTimeMillis() + ".png";
        return Paths.get(shotRoot, name).toString();
    }

    /** 从 stdout 中取最后一个 JSON 对象（脚本只输出一个，这里容错日志噪声） */
    private JsonNode parseLastJson(String out) {
        if (out == null || out.isBlank()) return null;
        String s = out.trim();
        int start = s.lastIndexOf('{');
        int end = s.lastIndexOf('}');
        if (start < 0 || end <= start) return null;
        try {
            return mapper.readTree(s.substring(start, end + 1));
        } catch (Exception e) {
            return null;
        }
    }

    private static String text(JsonNode root, String key) {
        JsonNode n = root.path(key);
        return n.isMissingNode() || n.isNull() ? "" : n.asText();
    }

    private static int arrLen(JsonNode root, String key) {
        JsonNode n = root.path(key);
        return n.isArray() ? n.size() : 0;
    }

    private static String buildDetail(JsonNode root) {
        StringBuilder sb = new StringBuilder();
        appendArr(sb, "consoleErrors", root);
        appendArr(sb, "pageErrors", root);
        appendArr(sb, "httpErrors", root);
        appendArr(sb, "failedRequests", root);
        String v = sb.toString();
        return v.length() > 2000 ? v.substring(0, 2000) : v;
    }

    private static void appendArr(StringBuilder sb, String key, JsonNode root) {
        JsonNode n = root.path(key);
        if (!n.isArray()) return;
        for (JsonNode x : n) {
            if (sb.length() > 0) sb.append("; ");
            sb.append(key).append(": ").append(x.asText());
        }
    }

    /** 供测试注入脚本根目录（避免依赖工作目录） */
    public void setShotRoot(String shotRoot) { this.shotRoot = shotRoot; }
}
