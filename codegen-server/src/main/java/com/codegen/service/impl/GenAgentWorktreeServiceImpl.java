package com.codegen.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.codegen.common.exception.BusinessException;
import com.codegen.dto.AgentRunStartDTO;
import com.codegen.entity.GenAgentRun;
import com.codegen.entity.GenAgentWorktree;
import com.codegen.mapper.GenAgentRunMapper;
import com.codegen.mapper.GenAgentWorktreeMapper;
import com.codegen.service.GenAgentWorktreeService;
import com.codegen.vo.AgentPlanVO;
import com.codegen.vo.AgentRunVO;
import com.codegen.vo.AgentSummaryVO;
import com.codegen.vo.AgentWorktreeVO;
import com.codegen.vo.AgentWriterVO;
import com.codegen.vo.AgentZeroDiffVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ThreadLocalRandom;

/**
 * V10.5 隔离式多 Agent 编排实现：把「写盘隔离」做成独立编排层，Writer 仍是纯函数。
 *
 * <ul>
 *   <li>ISOLATED：4 Writer 并行各写 {base}/{runNo}/wt-{code}，主流程调 {@link #merge} 单点收口到 {base}/{runNo}/main；</li>
 *   <li>SHARED：开关 OFF 的旧路径直写 {base}/{runNo}/shared，行为与 V10.4 逐字节一致；</li>
 *   <li>zero-diff：同参数两种模式各产一棵树，逐文件 SHA-256 对比。</li>
 * </ul>
 */
@Service
public class GenAgentWorktreeServiceImpl implements GenAgentWorktreeService {

    private static final List<AgentWriterCatalog.WriterSpec> SPECS = AgentWriterCatalog.WRITERS;
    private static final DateTimeFormatter RUN_NO_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS");

    @Value("${gen.agent.worktree.base-dir:./worktrees/v105}")
    private String baseDirProp;

    @Autowired
    private GenAgentRunMapper runMapper;

    @Autowired
    private GenAgentWorktreeMapper worktreeMapper;

    // ------------------------------------------------------------------ plan

    @Override
    public AgentPlanVO plan() {
        AgentPlanVO vo = new AgentPlanVO();
        vo.setWriterTotal(SPECS.size());
        vo.setBaseDir(baseDir().toString());
        for (AgentWriterCatalog.WriterSpec s : SPECS) {
            AgentWriterVO w = new AgentWriterVO();
            w.setCode(s.code());
            w.setName(s.name());
            w.setDesc(s.desc());
            w.setDomainDesc(s.domainDesc());
            w.setDomains(AgentWriterCatalog.resolveDomains(s, "com.demo"));
            vo.getWriters().add(w);
        }
        int overlap = AgentWriterCatalog.overlapPairs("com.demo");
        vo.setOverlapCount(overlap);
        vo.setZeroOverlap(overlap == 0);
        vo.getRules().add("事前文件域切分：4 Writer 的域前缀两两不互为前缀，冲突不靠事后检测");
        vo.getRules().add("物理隔离：每个 Writer 独占一个 worktree 目录，越域路径写盘前即被拒（fail-closed）");
        vo.getRules().add("单点收口：接线 / 冲突消解 / 验收只在主流程 merge 一处发生，按 Writer 顺序 + 路径字典序串行落盘");
        vo.getRules().add("零 diff 契约：开关 OFF（SHARED 直写）与 ISOLATED+merge 两棵产物树逐文件 SHA-256 一致");
        return vo;
    }

    // ------------------------------------------------------------------ start

    @Override
    public AgentRunVO start(AgentRunStartDTO dto) {
        AgentRunStartDTO req = dto == null ? new AgentRunStartDTO() : dto;
        String mode = req.getMode() == null || req.getMode().isBlank() ? "ISOLATED" : req.getMode().trim().toUpperCase();
        if (!"ISOLATED".equals(mode) && !"SHARED".equals(mode)) {
            throw new BusinessException(400, "mode 仅支持 ISOLATED / SHARED");
        }
        AgentOrchestrator.RenderParams params = toParams(req);
        String runNo = newRunNo("WT");
        Path runDir = baseDir().resolve(runNo);
        Path targetDir = resolveTargetDir(req.getTargetDir(),
                runDir.resolve("ISOLATED".equals(mode) ? "main" : "shared"));

        long t0 = System.nanoTime();
        GenAgentRun run = new GenAgentRun();
        run.setRunNo(runNo);
        run.setProjectId(req.getProjectId() == null ? 0L : req.getProjectId());
        run.setPurpose("RUN");
        run.setMode(mode);
        run.setPkg(params.pkg());
        run.setWriterTotal(SPECS.size());
        run.setBaseDir(runDir.toString());
        run.setTargetDir(targetDir.toString());

        List<AgentOrchestrator.WriterTask> tasks;
        int conflicts;
        if ("ISOLATED".equals(mode)) {
            tasks = AgentOrchestrator.runIsolated(SPECS, params, runDir);
            conflicts = 0;
            run.setStatus("ISOLATED_READY");
            run.setMergedTotal(0);
            run.setTreeDigest(pendingDigest(tasks));
        } else {
            tasks = AgentOrchestrator.runShared(SPECS, params, targetDir);
            conflicts = AgentOrchestrator.sharedConflictCount(SPECS, params);
            run.setStatus(anyFailed(tasks) ? "FAILED" : "SHARED_DONE");
            run.setMergedTotal(sumFiles(tasks));
            run.setTreeDigest(treeDigest(targetDir));
        }
        int fileTotal = sumFiles(tasks);
        int violations = sumViolations(tasks);
        boolean failed = anyFailed(tasks);
        long ms = (System.nanoTime() - t0) / 1_000_000;
        if (failed && "ISOLATED".equals(mode)) {
            run.setStatus("FAILED");
        }
        run.setFileTotal(fileTotal);
        run.setConflictTotal(conflicts);
        run.setDomainViolationTotal(violations);
        run.setDurationMs(ms);
        run.setSummary(flagSummary(run));
        runMapper.insert(run);
        saveWorktrees(run.getId(), tasks, null, params.pkg());
        return detail(run.getId());
    }

    // ------------------------------------------------------------------ merge

    @Override
    public AgentRunVO merge(Long runId) {
        GenAgentRun run = requireRun(runId);
        if (!"RUN".equals(run.getPurpose())) {
            throw new BusinessException(400, "零 diff 验证运行已内置收口，无需再合并");
        }
        if (!"ISOLATED".equals(run.getMode())) {
            throw new BusinessException(400, "仅隔离模式待收口运行可收口");
        }
        if ("MERGED".equals(run.getStatus())) {
            throw new BusinessException(400, "该运行已完成收口");
        }
        if (!"ISOLATED_READY".equals(run.getStatus())) {
            throw new BusinessException(400, "当前状态不可收口：" + run.getStatus());
        }
        List<GenAgentWorktree> wts = listWorktrees(runId);
        List<AgentOrchestrator.WriterTask> tasks = new ArrayList<>();
        for (GenAgentWorktree wt : wts) {
            tasks.add(new AgentOrchestrator.WriterTask(wt.getWriterCode(), wt.getStatus(), wt.getWorktreePath(),
                    nz(wt.getFileCount()), wt.getDigest() == null ? "" : wt.getDigest(),
                    nzL(wt.getDurationMs()), List.of(), wt.getErrorMsg() == null ? "" : wt.getErrorMsg()));
        }
        long t0 = System.nanoTime();
        Path mainDir = Path.of(run.getTargetDir());
        AgentOrchestrator.MergeOutcome mo = AgentOrchestrator.merge(SPECS, tasks, mainDir, run.getPkg());
        long ms = (System.nanoTime() - t0) / 1_000_000;

        for (GenAgentWorktree wt : wts) {
            if ("DONE".equals(wt.getStatus())) {
                wt.setStatus("MERGED");
            }
            wt.setConflictCount(mo.conflictsByWriter().getOrDefault(wt.getWriterCode(), 0));
            worktreeMapper.updateById(wt);
        }
        run.setStatus("MERGED");
        run.setMergedTotal(mo.merged());
        run.setConflictTotal(nz(run.getConflictTotal()) + mo.conflicts());
        run.setTreeDigest(mo.digest());
        run.setDurationMs(nzL(run.getDurationMs()) + ms);
        run.setSummary("单点收口完成：合并 " + mo.merged() + " 文件，冲突 " + mo.conflicts() + "，耗时 " + ms + " ms");
        runMapper.updateById(run);
        return detail(runId);
    }

    // ------------------------------------------------------------------ zero diff

    @Override
    public AgentZeroDiffVO zeroDiff(AgentRunStartDTO dto) {
        AgentRunStartDTO req = dto == null ? new AgentRunStartDTO() : dto;
        AgentOrchestrator.RenderParams params = toParams(req);
        String runNo = newRunNo("ZD");
        Path runDir = baseDir().resolve(runNo);
        Path sharedDir = runDir.resolve("shared");
        Path isoRunDir = runDir.resolve("isolated");
        Path mainDir = isoRunDir.resolve("main");

        long t0 = System.nanoTime();
        // 1) 开关 OFF：旧路径直写
        List<AgentOrchestrator.WriterTask> sharedTasks = AgentOrchestrator.runShared(SPECS, params, sharedDir);
        // 2) 隔离：4 Writer 各写 worktree → 单点收口
        List<AgentOrchestrator.WriterTask> isoTasks = AgentOrchestrator.runIsolated(SPECS, params, isoRunDir);
        AgentOrchestrator.MergeOutcome mo = AgentOrchestrator.merge(SPECS, isoTasks, mainDir, params.pkg());
        // 3) 逐字节对比
        AgentOrchestrator.TreeDiff diff = AgentOrchestrator.compareTrees(sharedDir, mainDir);
        long ms = (System.nanoTime() - t0) / 1_000_000;
        int conflicts = mo.conflicts() + AgentOrchestrator.sharedConflictCount(SPECS, params);
        String verdict = diff.same() ? "ZERO_DIFF" : "DIFF";
        boolean failed = anyFailed(sharedTasks) || anyFailed(isoTasks);

        GenAgentRun run = new GenAgentRun();
        run.setRunNo(runNo);
        run.setProjectId(req.getProjectId() == null ? 0L : req.getProjectId());
        run.setPurpose("ZERO_DIFF");
        run.setMode("ISOLATED");
        run.setPkg(params.pkg());
        run.setStatus(failed ? "FAILED" : (diff.same() ? "VERIFIED_ZERO_DIFF" : "VERIFIED_DIFF"));
        run.setWriterTotal(SPECS.size());
        run.setFileTotal(sumFiles(isoTasks));
        run.setMergedTotal(mo.merged());
        run.setConflictTotal(conflicts);
        run.setDomainViolationTotal(sumViolations(isoTasks) + sumViolations(sharedTasks));
        run.setTreeDigest(diff.digestB());
        run.setDiffVerdict(verdict);
        run.setDurationMs(ms);
        run.setBaseDir(runDir.toString());
        run.setTargetDir(mainDir.toString());
        run.setSummary(diff.same()
                ? "零 diff 验证通过：SHARED " + diff.filesA() + " 文件 vs ISOLATED+merge " + diff.filesB()
                + " 文件逐字节一致，冲突 " + conflicts
                : "零 diff 验证失败：" + diff.mismatches().size() + " 处差异");
        runMapper.insert(run);
        saveWorktrees(run.getId(), isoTasks, mo.conflictsByWriter(), params.pkg());

        AgentZeroDiffVO vo = new AgentZeroDiffVO();
        vo.setRunId(run.getId());
        vo.setRunNo(runNo);
        vo.setVerdict(verdict);
        vo.setSharedFiles(diff.filesA());
        vo.setIsolatedFiles(diff.filesB());
        vo.setSharedDigest(diff.digestA());
        vo.setIsolatedDigest(diff.digestB());
        vo.setMismatchCount(diff.mismatches().size());
        vo.setMismatches(diff.mismatches().size() > 20 ? diff.mismatches().subList(0, 20) : diff.mismatches());
        vo.setConflictTotal(conflicts);
        vo.setMergedTotal(mo.merged());
        vo.setDurationMs(ms);
        vo.setSharedDir(sharedDir.toString());
        vo.setIsolatedDir(mainDir.toString());
        return vo;
    }

    // ------------------------------------------------------------------ queries

    @Override
    public List<AgentRunVO> runs(int limit) {
        int n = Math.max(1, Math.min(100, limit));
        List<GenAgentRun> list = runMapper.selectList(new LambdaQueryWrapper<GenAgentRun>()
                .orderByDesc(GenAgentRun::getCreateTime)
                .orderByDesc(GenAgentRun::getId)
                .last("LIMIT " + n));
        List<AgentRunVO> out = new ArrayList<>();
        for (GenAgentRun r : list) {
            out.add(toRunVO(r, false));
        }
        return out;
    }

    @Override
    public AgentRunVO detail(Long runId) {
        GenAgentRun run = requireRun(runId);
        return toRunVO(run, true);
    }

    @Override
    public AgentSummaryVO summary() {
        AgentSummaryVO vo = new AgentSummaryVO();
        List<GenAgentRun> all = runMapper.selectList(new LambdaQueryWrapper<>());
        long merged = 0, pending = 0, shared = 0, zdPass = 0, zdFail = 0, conflicts = 0, violations = 0, files = 0;
        for (GenAgentRun r : all) {
            String st = r.getStatus();
            if ("MERGED".equals(st)) {
                merged++;
            } else if ("ISOLATED_READY".equals(st)) {
                pending++;
            } else if ("SHARED_DONE".equals(st)) {
                shared++;
            } else if ("VERIFIED_ZERO_DIFF".equals(st)) {
                zdPass++;
            } else if ("VERIFIED_DIFF".equals(st)) {
                zdFail++;
            }
            conflicts += nz(r.getConflictTotal());
            violations += nz(r.getDomainViolationTotal());
            files += nz(r.getFileTotal());
        }
        vo.setRunTotal((long) all.size());
        vo.setMergedTotal(merged);
        vo.setPendingMergeTotal(pending);
        vo.setSharedDoneTotal(shared);
        vo.setZeroDiffPassed(zdPass);
        vo.setZeroDiffFailed(zdFail);
        vo.setConflictTotal(conflicts);
        vo.setViolationTotal(violations);
        vo.setFileTotal(files);
        vo.setWriterTotal(SPECS.size());
        vo.setBaseDir(baseDir().toString());
        return vo;
    }

    // ------------------------------------------------------------------ helpers

    private GenAgentRun requireRun(Long runId) {
        if (runId == null) {
            throw new BusinessException(400, "runId 必填");
        }
        GenAgentRun run = runMapper.selectById(runId);
        if (run == null) {
            throw new BusinessException(400, "运行不存在");
        }
        return run;
    }

    private List<GenAgentWorktree> listWorktrees(Long runId) {
        List<GenAgentWorktree> rows = worktreeMapper.selectList(new LambdaQueryWrapper<GenAgentWorktree>()
                .eq(GenAgentWorktree::getRunId, runId));
        List<GenAgentWorktree> ordered = new ArrayList<>();
        for (AgentWriterCatalog.WriterSpec s : SPECS) {
            for (GenAgentWorktree w : rows) {
                if (s.code().equals(w.getWriterCode())) {
                    ordered.add(w);
                }
            }
        }
        return ordered;
    }

    private void saveWorktrees(Long runId, List<AgentOrchestrator.WriterTask> tasks,
                               Map<String, Integer> conflictsByWriter, String pkg) {
        Map<String, Integer> perWriter = conflictsByWriter == null ? Map.of() : conflictsByWriter;
        for (AgentOrchestrator.WriterTask t : tasks) {
            AgentWriterCatalog.WriterSpec spec = specOf(t.code());
            GenAgentWorktree w = new GenAgentWorktree();
            w.setRunId(runId);
            w.setWriterCode(t.code());
            w.setWriterName(spec == null ? t.code() : spec.name());
            w.setDomain(spec == null ? "" : String.join(", ", AgentWriterCatalog.resolveDomains(spec, pkg)));
            w.setWorktreePath(t.dir());
            w.setStatus(conflictsByWriter != null ? ("DONE".equals(t.status()) ? "MERGED" : t.status()) : t.status());
            w.setFileCount(t.fileCount());
            w.setDigest(t.digest());
            w.setConflictCount(perWriter.getOrDefault(t.code(), 0));
            w.setDurationMs(t.durationMs());
            w.setErrorMsg(t.errorMsg() == null ? "" : truncate(t.errorMsg(), 480));
            worktreeMapper.insert(w);
        }
    }

    private AgentRunVO toRunVO(GenAgentRun r, boolean withWorktrees) {
        AgentRunVO vo = new AgentRunVO();
        vo.setId(r.getId());
        vo.setRunNo(r.getRunNo());
        vo.setProjectId(r.getProjectId());
        vo.setPurpose(r.getPurpose());
        vo.setMode(r.getMode());
        vo.setStatus(r.getStatus());
        vo.setWriterTotal(r.getWriterTotal());
        vo.setFileTotal(r.getFileTotal());
        vo.setMergedTotal(r.getMergedTotal());
        vo.setConflictTotal(r.getConflictTotal());
        vo.setDomainViolationTotal(r.getDomainViolationTotal());
        vo.setTreeDigest(r.getTreeDigest());
        vo.setDiffVerdict(r.getDiffVerdict());
        vo.setDurationMs(r.getDurationMs());
        vo.setBaseDir(r.getBaseDir());
        vo.setTargetDir(r.getTargetDir());
        vo.setSummary(r.getSummary());
        vo.setCreateTime(r.getCreateTime());
        if (withWorktrees) {
            for (GenAgentWorktree w : listWorktrees(r.getId())) {
                AgentWorktreeVO wv = new AgentWorktreeVO();
                wv.setId(w.getId());
                wv.setRunId(w.getRunId());
                wv.setWriterCode(w.getWriterCode());
                wv.setWriterName(w.getWriterName());
                wv.setDomain(w.getDomain());
                wv.setWorktreePath(w.getWorktreePath());
                wv.setStatus(w.getStatus());
                wv.setFileCount(w.getFileCount());
                wv.setDigest(w.getDigest());
                wv.setConflictCount(w.getConflictCount());
                wv.setDurationMs(w.getDurationMs());
                wv.setErrorMsg(w.getErrorMsg());
                vo.getWorktrees().add(wv);
            }
        }
        return vo;
    }

    private AgentOrchestrator.RenderParams toParams(AgentRunStartDTO d) {
        return new AgentOrchestrator.RenderParams(
                d.getProject(),
                d.getPkg(),
                d.getAppName(),
                null,
                d.getServerPort() == null ? 0 : d.getServerPort(),
                d.getWebPort() == null ? 0 : d.getWebPort(),
                d.getMicro() == null || d.getMicro(),
                d.getChartEnabled() == null || d.getChartEnabled(),
                d.getGwPrefix());
    }

    private Path baseDir() {
        return Path.of(baseDirProp == null || baseDirProp.isBlank() ? "./worktrees/v105" : baseDirProp)
                .toAbsolutePath().normalize();
    }

    private Path resolveTargetDir(String targetDir, Path fallback) {
        if (targetDir == null || targetDir.isBlank()) {
            return fallback.toAbsolutePath().normalize();
        }
        Path p = Path.of(targetDir.trim());
        if (!p.isAbsolute()) {
            throw new BusinessException(400, "targetDir 必须为绝对路径");
        }
        if (Files.exists(p) && !Files.isDirectory(p)) {
            throw new BusinessException(400, "targetDir 已存在且不是目录");
        }
        return p.normalize();
    }

    private static String newRunNo(String prefix) {
        return prefix + LocalDateTime.now().format(RUN_NO_FMT)
                + String.format("%02X", ThreadLocalRandom.current().nextInt(256));
    }

    private static String pendingDigest(List<AgentOrchestrator.WriterTask> tasks) {
        try {
            Map<String, String> union = new TreeMap<>();
            for (AgentOrchestrator.WriterTask t : tasks) {
                if (!"DONE".equals(t.status()) || t.dir().isBlank()) {
                    continue;
                }
                union.putAll(AgentOrchestrator.treeManifest(Path.of(t.dir())));
            }
            return AgentOrchestrator.manifestDigest(union);
        } catch (Exception e) {
            return "";
        }
    }

    private static String treeDigest(Path dir) {
        try {
            return AgentOrchestrator.manifestDigest(AgentOrchestrator.treeManifest(dir));
        } catch (Exception e) {
            return "";
        }
    }

    private static String flagSummary(GenAgentRun run) {
        if ("FAILED".equals(run.getStatus())) {
            return "运行失败：越域路径 " + run.getDomainViolationTotal() + " 条被拒（fail-closed）";
        }
        if ("ISOLATED_READY".equals(run.getStatus())) {
            return "4 Writer 并行隔离写盘完成：" + run.getFileTotal() + " 文件，" + run.getDomainViolationTotal()
                    + " 越域；待主流程单点收口";
        }
        return "开关 OFF 直写完成：" + run.getFileTotal() + " 文件，冲突 " + run.getConflictTotal() + "（与 V10.4 逐字节一致）";
    }

    private static AgentWriterCatalog.WriterSpec specOf(String code) {
        for (AgentWriterCatalog.WriterSpec s : SPECS) {
            if (s.code().equals(code)) {
                return s;
            }
        }
        return null;
    }

    private static boolean anyFailed(List<AgentOrchestrator.WriterTask> tasks) {
        for (AgentOrchestrator.WriterTask t : tasks) {
            if (!"DONE".equals(t.status())) {
                return true;
            }
        }
        return false;
    }

    private static int sumFiles(List<AgentOrchestrator.WriterTask> tasks) {
        int n = 0;
        for (AgentOrchestrator.WriterTask t : tasks) {
            n += t.fileCount();
        }
        return n;
    }

    private static int sumViolations(List<AgentOrchestrator.WriterTask> tasks) {
        int n = 0;
        for (AgentOrchestrator.WriterTask t : tasks) {
            n += t.violations().size();
        }
        return n;
    }

    private static int nz(Integer v) {
        return v == null ? 0 : v;
    }

    private static long nzL(Long v) {
        return v == null ? 0L : v;
    }

    private static String truncate(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max);
    }
}
