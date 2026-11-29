package com.codegen.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.codegen.common.exception.BusinessException;
import com.codegen.dto.*;
import com.codegen.entity.*;
import com.codegen.mapper.*;
import com.codegen.service.InspectExecutor;
import com.codegen.service.InspectService;
import com.codegen.vo.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 截图验收巡检服务实现（V4.30 M2.4 / V9.29）。
 *
 * <p>单一实现原则：错误判定口径与 ui-check.mjs / inspect-page.mjs 一致（四类错误全集），
 * 视觉阈值严格大于判崩坏，基线缺失不误判，签名后不可重跑。
 */
@Service
public class InspectServiceImpl implements InspectService {

    private static final DateTimeFormatter DTF = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final int MAX_PAGES = 200;

    @Autowired private GenInspectTaskMapper taskMapper;
    @Autowired private GenInspectPageMapper pageMapper;
    @Autowired private GenInspectBaselineMapper baselineMapper;
    @Autowired private GenInspectSignatureMapper signatureMapper;
    @Autowired private InspectExecutor executor;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createTask(InspectTaskCreateDTO dto) {
        if (!dto.getBaseUrl().matches("^https?://.+")) {
            throw new BusinessException(400, "baseUrl 必须以 http(s):// 开头");
        }
        List<InspectTaskCreateDTO.InspectPageItemDTO> pages = dto.getPages();
        if (pages == null || pages.isEmpty()) throw new BusinessException(400, "页面清单不能为空");
        if (pages.size() > MAX_PAGES) throw new BusinessException(400, "单次任务最多 " + MAX_PAGES + " 页，请分批");

        GenInspectTask task = new GenInspectTask();
        task.setProjectId(dto.getProjectId());
        task.setTaskName(dto.getTaskName());
        task.setBaseUrl(dto.getBaseUrl());
        task.setPageLimit(Math.min(MAX_PAGES, pages.size()));
        task.setThreshold(dto.getThreshold() == null ? new BigDecimal("0.1500") : dto.getThreshold());
        task.setStatus(GenInspectTask.STATUS_PENDING);
        task.setPageTotal(pages.size());
        // 审计字段走 DB 默认值，此处只补业务字段
        taskMapper.insert(task);

        for (InspectTaskCreateDTO.InspectPageItemDTO item : pages) {
            GenInspectPage p = new GenInspectPage();
            p.setTaskId(task.getId());
            p.setPagePath(item.getPagePath());
            p.setPageName(item.getPageName() == null ? "" : item.getPageName());
            p.setStatus(GenInspectPage.STATUS_PENDING);
            p.setConsoleErr(0); p.setPageErr(0); p.setHttpErr(0); p.setFailedReq(0);
            p.setEmptyTable(false);
            p.setVisualDiff(BigDecimal.ZERO);
            p.setVisualBreak(false);
            p.setDurationMs(0);
            p.setConsoleDetail("");
            p.setScreenshot("");
            pageMapper.insert(p);
        }
        return task.getId();
    }

    @Override
    public Page<InspectTaskVO> taskPage(InspectTaskPageDTO dto) {
        LambdaQueryWrapper<GenInspectTask> qw = new LambdaQueryWrapper<>();
        if (dto.getProjectId() != null) qw.eq(GenInspectTask::getProjectId, dto.getProjectId());
        if (StringUtils.hasText(dto.getStatus())) qw.eq(GenInspectTask::getStatus, dto.getStatus());
        if (StringUtils.hasText(dto.getKeyword())) qw.like(GenInspectTask::getTaskName, dto.getKeyword());
        qw.orderByDesc(GenInspectTask::getCreateTime).orderByDesc(GenInspectTask::getId);
        Page<GenInspectTask> raw = taskMapper.selectPage(
                new Page<>(Math.max(1, dto.getPageNum()), Math.min(100, dto.getPageSize())), qw);
        Page<InspectTaskVO> vo = new Page<>(raw.getCurrent(), raw.getSize(), raw.getTotal());
        vo.setRecords(raw.getRecords().stream().map(this::toTaskVO).collect(Collectors.toList()));
        return vo;
    }

    @Override
    public InspectTaskVO task(Long id) {
        GenInspectTask t = taskMapper.selectById(id);
        if (t == null) throw new BusinessException(404, "巡检任务不存在: " + id);
        return toTaskVO(t);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public InspectRunVO run(InspectRunDTO dto) {
        GenInspectTask task = taskMapper.selectById(dto.getTaskId());
        if (task == null) throw new BusinessException(404, "巡检任务不存在: " + dto.getTaskId());
        if (StringUtils.hasText(task.getConclusion())) {
            throw new BusinessException(400, "任务已签名(" + task.getConclusion() + ")，不可重跑");
        }
        List<GenInspectPage> pages = pageMapper.selectList(
                new LambdaQueryWrapper<GenInspectPage>().eq(GenInspectPage::getTaskId, task.getId())
                        .orderByAsc(GenInspectPage::getId));

        InspectRunVO vo = new InspectRunVO();
        vo.setTaskId(task.getId());
        vo.setDryRun(Boolean.TRUE.equals(dto.getDryRun()));
        vo.setPageTotal(pages.size());

        // dryRun：只返回页面清单，不启动浏览器
        if (Boolean.TRUE.equals(dto.getDryRun())) {
            vo.setPages(pages.stream().map(p -> p.getPagePath() + " (" + p.getPageName() + ")").collect(Collectors.toList()));
            vo.setStatus(task.getStatus());
            return vo;
        }

        // 实跑：逐页巡检
        task.setStatus(GenInspectTask.STATUS_RUNNING);
        taskMapper.updateById(task);
        for (GenInspectPage p : pages) {
            InspectExecutor.PageObservation obs = executor.inspect(
                    task.getBaseUrl(), p.getPagePath(), null, null);
            if (!obs.scriptOk) {
                p.setStatus(GenInspectPage.STATUS_ERROR);
                p.setConsoleDetail(obs.errorMsg);
            } else {
                applyObservation(task, p, obs);
            }
            p.setDurationMs(obs.durationMs);
            if (!obs.screenshotPath.isBlank()) p.setScreenshot(toRelative(obs.screenshotPath));
            pageMapper.updateById(p);
        }

        // 汇总任务级统计（口径 = 明细页状态统计）
        refreshTaskSummary(task, pages);
        vo.setPages(pages.stream().map(p -> String.valueOf(p.getId())).collect(Collectors.toList()));
        vo.setPagePass(task.getPagePass());
        vo.setPageFail(task.getPageFail());
        vo.setStatus(task.getStatus());
        vo.setErrorMsg(task.getErrorMsg());
        return vo;
    }

    /** 把单页观测落进页面实体：四类错误 → 状态，视觉比对 → diff/崩坏 */
    private void applyObservation(GenInspectTask task, GenInspectPage p, InspectExecutor.PageObservation obs) {
        p.setTitle(obs.title);
        p.setConsoleErr(obs.consoleErr);
        p.setPageErr(obs.pageErr);
        p.setHttpErr(obs.httpErr);
        p.setFailedReq(obs.failedReq);
        p.setEmptyTable(obs.emptyTable);
        p.setConsoleDetail(obs.consoleDetail);

        // 判定：四类错误任一 >0 或 空表格 → FAIL
        boolean errorHit = obs.consoleErr > 0 || obs.pageErr > 0 || obs.httpErr > 0
                || obs.failedReq > 0 || obs.emptyTable;

        // 视觉回归：查该项目该页基线
        GenInspectBaseline baseline = baselineMapper.selectOne(new LambdaQueryWrapper<GenInspectBaseline>()
                .eq(GenInspectBaseline::getProjectId, task.getProjectId())
                .eq(GenInspectBaseline::getPagePath, p.getPagePath())
                .last("limit 1"));
        Path baselinePath = null;
        if (baseline != null && StringUtils.hasText(baseline.getScreenshot())) {
            baselinePath = Paths.get(baseline.getScreenshot());
        }
        InspectExecutor.VisualResult vr = executor.compare(obs.screenshotPath, baselinePath, task.getThreshold());
        if (vr == null) vr = new InspectExecutor.VisualResult(); // 防御：执行器异常时按无崩坏处理
        p.setVisualDiff(vr.diff);
        p.setVisualBreak(vr.broken);

        if (errorHit) {
            p.setStatus(GenInspectPage.STATUS_FAIL);
        } else if (baseline == null || baselinePath == null) {
            p.setStatus(GenInspectPage.STATUS_BASELINE_MISSING);
        } else if (vr.broken) {
            p.setStatus(GenInspectPage.STATUS_FAIL);
        } else {
            p.setStatus(GenInspectPage.STATUS_PASS);
        }
    }

    /** 汇总任务统计，口径严格等于明细页状态 */
    private void refreshTaskSummary(GenInspectTask task, List<GenInspectPage> pages) {
        int pass = 0, fail = 0, console = 0, pageE = 0, http = 0, empty = 0, visual = 0;
        for (GenInspectPage p : pages) {
            if (GenInspectPage.STATUS_PASS.equals(p.getStatus())) pass++;
            else if (!GenInspectPage.STATUS_PENDING.equals(p.getStatus())) fail++;
            console += n(p.getConsoleErr());
            pageE += n(p.getPageErr());
            http += n(p.getHttpErr());
            if (Boolean.TRUE.equals(p.getEmptyTable())) empty++;
            if (Boolean.TRUE.equals(p.getVisualBreak())) visual++;
        }
        task.setPageTotal(pages.size());
        task.setPagePass(pass);
        task.setPageFail(fail);
        task.setConsoleErr(console);
        task.setPageErr(pageE);
        task.setHttpErr(http);
        task.setEmptyTable(empty);
        task.setVisualBreak(visual);
        task.setStatus(GenInspectTask.STATUS_SUCCESS);
        task.setErrorMsg("");
        taskMapper.updateById(task);
    }

    @Override
    public Page<InspectPageVO> pagePage(InspectPagePageDTO dto) {
        LambdaQueryWrapper<GenInspectPage> qw = new LambdaQueryWrapper<GenInspectPage>()
                .eq(GenInspectPage::getTaskId, dto.getTaskId());
        if (StringUtils.hasText(dto.getStatus())) qw.eq(GenInspectPage::getStatus, dto.getStatus());
        qw.orderByAsc(GenInspectPage::getId);
        Page<GenInspectPage> raw = pageMapper.selectPage(
                new Page<>(Math.max(1, dto.getPageNum()), Math.min(200, dto.getPageSize())), qw);
        Page<InspectPageVO> vo = new Page<>(raw.getCurrent(), raw.getSize(), raw.getTotal());
        vo.setRecords(raw.getRecords().stream().map(this::toPageVO).collect(Collectors.toList()));
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long setBaseline(InspectBaselineDTO dto) {
        GenInspectPage p = pageMapper.selectById(dto.getPageId());
        if (p == null) throw new BusinessException(404, "页面结果不存在: " + dto.getPageId());
        if (!StringUtils.hasText(p.getScreenshot())) {
            throw new BusinessException(400, "该页没有截图，不能设为基线");
        }
        GenInspectTask task = taskMapper.selectById(p.getTaskId());
        Long projectId = dto.getProjectId() != null ? dto.getProjectId() : (task == null ? null : task.getProjectId());
        Path shot = Paths.get(p.getScreenshot());
        if (!java.nio.file.Files.isRegularFile(shot)) {
            // 相对路径转工作目录下的 shotRoot（截图落盘根）
            shot = Paths.get("inspect-shots", p.getScreenshot());
        }
        if (!java.nio.file.Files.isRegularFile(shot)) {
            throw new BusinessException(400, "截图文件不存在，不能设为基线: " + p.getScreenshot());
        }
        String hash = executor.imageHash(shot);

        GenInspectBaseline existing = baselineMapper.selectOne(new LambdaQueryWrapper<GenInspectBaseline>()
                .eq(GenInspectBaseline::getProjectId, projectId)
                .eq(GenInspectBaseline::getPagePath, p.getPagePath())
                .last("limit 1"));
        if (existing != null) {
            existing.setScreenshot(p.getScreenshot());
            existing.setImageHash(hash);
            existing.setSetBy("admin");
            existing.setSetTime(LocalDateTime.now());
            baselineMapper.updateById(existing);
            return existing.getId();
        }
        GenInspectBaseline b = new GenInspectBaseline();
        b.setProjectId(projectId);
        b.setPagePath(p.getPagePath());
        b.setScreenshot(p.getScreenshot());
        b.setImageHash(hash);
        b.setSetBy("admin");
        b.setSetTime(LocalDateTime.now());
        baselineMapper.insert(b);
        // 页面状态从 BASELINE_MISSING 翻正
        if (GenInspectPage.STATUS_BASELINE_MISSING.equals(p.getStatus())) {
            p.setStatus(GenInspectPage.STATUS_PASS);
            pageMapper.updateById(p);
        }
        return b.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long sign(InspectSignatureDTO dto) {
        GenInspectTask task = taskMapper.selectById(dto.getTaskId());
        if (task == null) throw new BusinessException(404, "巡检任务不存在: " + dto.getTaskId());
        if (!GenInspectTask.CONCLUSION_PASS.equals(dto.getConclusion())
                && !GenInspectTask.CONCLUSION_REJECT.equals(dto.getConclusion())) {
            throw new BusinessException(400, "结论只能是 PASS 或 REJECT");
        }
        if (StringUtils.hasText(task.getConclusion())) {
            throw new BusinessException(400, "任务已签名，不可重复签名");
        }
        String signer = StringUtils.hasText(dto.getSignBy()) ? dto.getSignBy() : "admin";
        LocalDateTime now = LocalDateTime.now();

        GenInspectSignature sig = new GenInspectSignature();
        sig.setTaskId(task.getId());
        sig.setConclusion(dto.getConclusion());
        sig.setOpinion(dto.getOpinion() == null ? "" : dto.getOpinion());
        sig.setSignBy(signer);
        sig.setSignTime(now);
        signatureMapper.insert(sig);

        task.setConclusion(dto.getConclusion());
        task.setOpinion(sig.getOpinion());
        task.setSignBy(signer);
        task.setSignTime(now);
        taskMapper.updateById(task);
        return sig.getId();
    }

    @Override
    public InspectOverviewVO overview(Long projectId) {
        List<GenInspectTask> tasks = taskMapper.selectList(
                new LambdaQueryWrapper<GenInspectTask>().eq(projectId != null, GenInspectTask::getProjectId, projectId));
        InspectOverviewVO vo = new InspectOverviewVO();
        vo.setTaskTotal((long) tasks.size());
        long pageTotal = 0, pass = 0, fail = 0, console = 0, empty = 0, visual = 0;
        String latest = "";
        for (GenInspectTask t : tasks) {
            pageTotal += n(t.getPageTotal());
            pass += n(t.getPagePass());
            fail += n(t.getPageFail());
            console += n(t.getConsoleErr());
            empty += n(t.getEmptyTable());
            visual += n(t.getVisualBreak());
            String ct = fmt(t.getCreateTime());
            if (ct.compareTo(latest) > 0) latest = ct;
        }
        vo.setPageTotal(pageTotal);
        vo.setPagePass(pass);
        vo.setPageFail(fail);
        vo.setConsoleErr(console);
        vo.setEmptyTable(empty);
        vo.setVisualBreak(visual);
        vo.setLatestTime(latest);
        return vo;
    }

    // ---------- 转换与工具 ----------

    private InspectTaskVO toTaskVO(GenInspectTask t) {
        InspectTaskVO v = new InspectTaskVO();
        v.setId(t.getId());
        v.setProjectId(t.getProjectId());
        v.setTaskName(t.getTaskName());
        v.setBaseUrl(t.getBaseUrl());
        v.setPageLimit(t.getPageLimit());
        v.setThreshold(t.getThreshold());
        v.setStatus(t.getStatus());
        v.setPageTotal(t.getPageTotal());
        v.setPagePass(t.getPagePass());
        v.setPageFail(t.getPageFail());
        v.setConsoleErr(t.getConsoleErr());
        v.setPageErr(t.getPageErr());
        v.setHttpErr(t.getHttpErr());
        v.setEmptyTable(t.getEmptyTable());
        v.setVisualBreak(t.getVisualBreak());
        v.setErrorMsg(t.getErrorMsg());
        v.setConclusion(t.getConclusion());
        v.setOpinion(t.getOpinion());
        v.setSignBy(t.getSignBy());
        v.setSignTime(fmt(t.getSignTime()));
        v.setCreateTime(fmt(t.getCreateTime()));
        int denom = n(t.getPagePass()) + n(t.getPageFail());
        v.setPassRate(denom == 0 ? null : BigDecimal.valueOf(n(t.getPagePass()))
                .divide(BigDecimal.valueOf(denom), 4, RoundingMode.HALF_UP));
        return v;
    }

    private InspectPageVO toPageVO(GenInspectPage p) {
        InspectPageVO v = new InspectPageVO();
        v.setId(p.getId());
        v.setTaskId(p.getTaskId());
        v.setPagePath(p.getPagePath());
        v.setPageName(p.getPageName());
        v.setTitle(p.getTitle());
        v.setStatus(p.getStatus());
        v.setConsoleErr(p.getConsoleErr());
        v.setPageErr(p.getPageErr());
        v.setHttpErr(p.getHttpErr());
        v.setFailedReq(p.getFailedReq());
        v.setEmptyTable(p.getEmptyTable());
        v.setVisualDiff(p.getVisualDiff());
        v.setVisualBreak(p.getVisualBreak());
        v.setScreenshot(p.getScreenshot());
        v.setConsoleDetail(p.getConsoleDetail());
        v.setDurationMs(p.getDurationMs());
        v.setCreateTime(fmt(p.getCreateTime()));
        return v;
    }

    private static String fmt(LocalDateTime t) { return t == null ? "" : t.format(DTF); }

    private static int n(Integer v) { return v == null ? 0 : v; }

    private static String toRelative(String abs) {
        int i = abs.indexOf("inspect/");
        return i >= 0 ? abs.substring(i) : abs;
    }
}
