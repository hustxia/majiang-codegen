package com.codegen.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.codegen.common.exception.BusinessException;
import com.codegen.dto.InspectSignatureDTO;
import com.codegen.dto.InspectTaskCreateDTO;
import com.codegen.dto.ReleaseChainCreateDTO;
import com.codegen.dto.ReleaseInspectDTO;
import com.codegen.dto.ReleasePageDTO;
import com.codegen.dto.ReleaseSignDTO;
import com.codegen.entity.GenInspectSignature;
import com.codegen.entity.GenInspectTask;
import com.codegen.entity.GenQualityReport;
import com.codegen.entity.GenReleaseChain;
import com.codegen.mapper.GenInspectSignatureMapper;
import com.codegen.mapper.GenInspectTaskMapper;
import com.codegen.mapper.GenQualityReportMapper;
import com.codegen.mapper.GenReleaseChainMapper;
import com.codegen.service.InspectService;
import com.codegen.service.QualityGateService;
import com.codegen.service.ReleaseChainService;
import com.codegen.vo.GenQualityGateVO;
import com.codegen.vo.ReleaseChainVO;
import com.codegen.vo.ReleaseOverviewVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 集成发布交付链服务实现（V4.30 W13 / V9.30）。
 *
 * <p>状态机迁移集中在 assertTransition / updateAfterGate / updateAfterInspect / markSigned；
 * 业务全部转发唯一实现：门禁 {@link QualityGateService#run}、巡检与签名 {@link InspectService}。
 */
@Service
public class ReleaseChainServiceImpl implements ReleaseChainService {

    private static final DateTimeFormatter DTF = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final int MAX_TABLES = 100;

    @Autowired private GenReleaseChainMapper chainMapper;
    @Autowired private GenQualityReportMapper qualityReportMapper;
    @Autowired private GenInspectTaskMapper inspectTaskMapper;
    @Autowired private GenInspectSignatureMapper signatureMapper;
    @Autowired private QualityGateService qualityGateService;
    @Autowired private InspectService inspectService;

    // ==================== F-02 创建链 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(ReleaseChainCreateDTO dto) {
        Long unfinished = chainMapper.selectCount(new LambdaQueryWrapper<GenReleaseChain>()
                .eq(GenReleaseChain::getProjectId, dto.getProjectId())
                .notIn(GenReleaseChain::getStatus,
                        GenReleaseChain.STATUS_SIGNED, GenReleaseChain.STATUS_REJECTED));
        if (unfinished != null && unfinished > 0) {
            throw new BusinessException(400, "该项目已有未完结的交付链（" + unfinished
                    + " 条），请先签名或驳回后再新建");
        }
        if (dto.getTableIds() != null && dto.getTableIds().size() > MAX_TABLES) {
            throw new BusinessException(400, "门禁扫描表最多 " + MAX_TABLES + " 张，请分批");
        }
        GenReleaseChain chain = new GenReleaseChain();
        chain.setProjectId(dto.getProjectId());
        chain.setPipelineId(dto.getPipelineId());
        chain.setChainName(dto.getChainName());
        chain.setTableIds(joinIds(dto.getTableIds()));
        chain.setStatus(GenReleaseChain.STATUS_INIT);
        chain.setGateStatus("");
        chain.setBlockerCount(0);
        chain.setInspectStatus("");
        chain.setSignConclusion("");
        chain.setSignBy("");
        chain.setLastMsg("链已创建，等待门禁卡点");
        chainMapper.insert(chain);
        return chain.getId();
    }

    // ==================== F-06 分页 / 详情 / 汇总 ====================

    @Override
    public Page<ReleaseChainVO> page(ReleasePageDTO dto) {
        LambdaQueryWrapper<GenReleaseChain> qw = new LambdaQueryWrapper<>();
        if (dto.getProjectId() != null) qw.eq(GenReleaseChain::getProjectId, dto.getProjectId());
        if (StringUtils.hasText(dto.getStatus())) qw.eq(GenReleaseChain::getStatus, dto.getStatus());
        qw.orderByDesc(GenReleaseChain::getCreateTime).orderByDesc(GenReleaseChain::getId);
        Page<GenReleaseChain> raw = chainMapper.selectPage(
                new Page<>(Math.max(1, dto.getPageNum()), Math.min(100, dto.getPageSize())), qw);
        Page<ReleaseChainVO> vo = new Page<>(raw.getCurrent(), raw.getSize(), raw.getTotal());
        vo.setRecords(raw.getRecords().stream().map(this::toChainVO).collect(Collectors.toList()));
        return vo;
    }

    @Override
    public ReleaseChainVO detail(Long id) {
        GenReleaseChain chain = requireChain(id);
        ReleaseChainVO vo = toChainVO(chain);
        vo.setGateReport(gateSummary(chain.getGateReportId()));
        vo.setInspectSummary(inspectSummary(chain.getInspectTaskId()));
        vo.setSignature(signatureSummary(chain.getSignatureId()));
        return vo;
    }

    @Override
    public ReleaseOverviewVO overview(Long projectId) {
        List<GenReleaseChain> chains = chainMapper.selectList(
                new LambdaQueryWrapper<GenReleaseChain>()
                        .eq(projectId != null, GenReleaseChain::getProjectId, projectId));
        ReleaseOverviewVO vo = new ReleaseOverviewVO();
        vo.setProjectId(projectId);
        vo.setChainTotal((long) chains.size());
        String latest = "";
        for (GenReleaseChain c : chains) {
            switch (c.getStatus() == null ? "" : c.getStatus()) {
                case GenReleaseChain.STATUS_SIGNED -> vo.setSigned(vo.getSigned() + 1);
                case GenReleaseChain.STATUS_REJECTED -> vo.setRejected(vo.getRejected() + 1);
                case GenReleaseChain.STATUS_GATE_FAIL -> vo.setGateFail(vo.getGateFail() + 1);
                default -> vo.setInProgress(vo.getInProgress() + 1);
            }
            String ct = c.getCreateTime() == null ? "" : DTF.format(c.getCreateTime());
            if (ct.compareTo(latest) > 0) latest = ct;
        }
        vo.setLatestTime(latest);
        return vo;
    }

    // ==================== F-03 门禁卡点 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public GenQualityGateVO runGate(Long id, List<Long> tableIds) {
        GenReleaseChain chain = requireChain(id);
        assertNotTerminal(chain, "门禁");
        if (StringUtils.hasText(chain.getSignConclusion())) {
            throw new BusinessException(400, "链已签名(" + chain.getSignConclusion() + ")，不可重跑门禁");
        }
        List<Long> ids = (tableIds != null && !tableIds.isEmpty()) ? tableIds : parseIds(chain.getTableIds());
        if (ids.isEmpty()) {
            throw new BusinessException(400, "门禁扫描表清单为空，请在创建链或本次请求中传入 tableIds");
        }
        if (ids.size() > MAX_TABLES) {
            throw new BusinessException(400, "门禁扫描表最多 " + MAX_TABLES + " 张，请分批");
        }

        GenQualityGateVO gate = qualityGateService.run(ids);
        boolean pass = GenQualityGateVO.STATUS_PASS.equals(gate.getStatus()) && !gate.isBlocked();

        chain.setGateReportId(gate.getReportId());
        chain.setGateStatus(pass ? GenQualityGateVO.STATUS_PASS : GenQualityGateVO.STATUS_FAIL);
        chain.setBlockerCount(gate.getBlockerCount() == null ? 0 : gate.getBlockerCount());
        chain.setGateTime(LocalDateTime.now());
        chain.setStatus(pass ? GenReleaseChain.STATUS_GATE_PASS : GenReleaseChain.STATUS_GATE_FAIL);
        chain.setLastMsg(pass
                ? "门禁通过：" + gate.getFileCount() + " 个文件 / " + gate.getRuleCount() + " 条规则，"
                + gate.getWarnCount() + " 个警告"
                : "门禁拦截：命中 " + gate.getBlockerCount() + " 个 BLOCKER，修复后重跑门禁（报告 #"
                + gate.getReportId() + "）");
        chainMapper.updateById(chain);
        return gate;
    }

    // ==================== F-04 巡检卡点 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ReleaseChainVO.InspectSummary runInspect(Long id, ReleaseInspectDTO dto) {
        GenReleaseChain chain = requireChain(id);
        if (!GenReleaseChain.STATUS_GATE_PASS.equals(chain.getStatus())
                && !GenReleaseChain.STATUS_INSPECT_PASS.equals(chain.getStatus())) {
            throw new BusinessException(400, "巡检卡点要求链状态为 GATE_PASS，当前 " + chain.getStatus()
                    + "；请先通过门禁卡点");
        }

        Long taskId = dto.getTaskId();
        if (taskId == null) {
            taskId = createInspectTask(chain, dto.getTask());
        }
        GenInspectTask task = inspectTaskMapper.selectById(taskId);
        if (task == null) throw new BusinessException(404, "巡检任务不存在: " + taskId);

        com.codegen.dto.InspectRunDTO runDTO = new com.codegen.dto.InspectRunDTO();
        runDTO.setTaskId(taskId);
        runDTO.setDryRun(Boolean.TRUE.equals(dto.getDryRun()));
        inspectService.run(runDTO);

        // 重读任务拿最新统计（run 内部已落库）
        task = inspectTaskMapper.selectById(taskId);
        chain.setInspectTaskId(taskId);
        chain.setInspectTime(LocalDateTime.now());
        if (GenInspectTask.STATUS_FAILED.equals(task.getStatus())) {
            chain.setInspectStatus("PENDING");
            chain.setLastMsg("巡检执行失败：" + nz(task.getErrorMsg()) + "，链保持待重试");
        } else if (n(task.getPageFail()) == 0) {
            chain.setInspectStatus("PASS");
            chain.setStatus(GenReleaseChain.STATUS_INSPECT_PASS);
            chain.setLastMsg("巡检通过：" + task.getPageTotal() + " 页全 PASS（console 错误 "
                    + n(task.getConsoleErr()) + " / 空表格 " + n(task.getEmptyTable())
                    + " / 视觉崩坏 " + n(task.getVisualBreak()) + "）");
        } else {
            chain.setInspectStatus("FAIL");
            chain.setLastMsg("巡检未通过：失败页 " + task.getPageFail() + " / " + task.getPageTotal()
                    + "，修复后可重跑巡检");
        }
        chainMapper.updateById(chain);
        return inspectSummary(taskId);
    }

    /** 新建巡检任务（复用 V9.29 InspectService.createTask 唯一实现） */
    private Long createInspectTask(GenReleaseChain chain, ReleaseInspectDTO.TaskSpec spec) {
        if (spec == null) {
            throw new BusinessException(400, "请传入 taskId（绑定既有任务）或 task（新建任务参数）");
        }
        if (spec.getProjectId() == null) spec.setProjectId(chain.getProjectId());
        InspectTaskCreateDTO create = new InspectTaskCreateDTO();
        create.setProjectId(spec.getProjectId());
        create.setTaskName(spec.getTaskName());
        create.setBaseUrl(spec.getBaseUrl());
        create.setThreshold(spec.getThreshold());
        create.setToken(spec.getToken());
        create.setCookie(spec.getCookie());
        List<InspectTaskCreateDTO.InspectPageItemDTO> pages = new ArrayList<>();
        if (spec.getPages() != null) {
            for (ReleaseInspectDTO.PageItem item : spec.getPages()) {
                InspectTaskCreateDTO.InspectPageItemDTO p = new InspectTaskCreateDTO.InspectPageItemDTO();
                p.setPagePath(item.getPagePath());
                p.setPageName(item.getPageName());
                pages.add(p);
            }
        }
        create.setPages(pages);
        return inspectService.createTask(create);
    }

    // ==================== F-05 签名卡点 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long sign(Long id, ReleaseSignDTO dto) {
        GenReleaseChain chain = requireChain(id);
        boolean passSign = "PASS".equalsIgnoreCase(dto.getConclusion());
        boolean rejectSign = "REJECT".equalsIgnoreCase(dto.getConclusion());
        if (!passSign && !rejectSign) {
            throw new BusinessException(400, "conclusion 只能是 PASS 或 REJECT");
        }
        assertNotTerminal(chain, "签名");
        if (StringUtils.hasText(chain.getSignConclusion())) {
            throw new BusinessException(400, "链已签名(" + chain.getSignConclusion() + ")，不可重复签名");
        }
        if (passSign && !GenReleaseChain.STATUS_INSPECT_PASS.equals(chain.getStatus())) {
            throw new BusinessException(400, "PASS 签名要求链状态为 INSPECT_PASS（门禁与巡检双通过），当前 "
                    + chain.getStatus());
        }
        if (passSign && chain.getInspectTaskId() == null) {
            throw new BusinessException(400, "链尚未绑定巡检任务，无法落签名留痕");
        }
        // REJECT 允许任意未签名态：已绑定任务走 InspectService.sign 落签名留痕，
        // 未绑定任务（如门禁即 FAIL）只落链字段——驳回不依赖巡检证据
        Long signatureId = null;
        if (chain.getInspectTaskId() != null) {
            InspectSignatureDTO sigDTO = new InspectSignatureDTO();
            sigDTO.setTaskId(chain.getInspectTaskId());
            sigDTO.setConclusion(passSign ? GenInspectTask.CONCLUSION_PASS : GenInspectTask.CONCLUSION_REJECT);
            sigDTO.setOpinion(dto.getOpinion());
            sigDTO.setSignBy(dto.getSignBy());
            signatureId = inspectService.sign(sigDTO);
        }

        chain.setSignatureId(signatureId);
        chain.setSignConclusion(passSign ? "PASS" : "REJECT");
        chain.setSignBy(StringUtils.hasText(dto.getSignBy()) ? dto.getSignBy() : "admin");
        chain.setSignTime(LocalDateTime.now());
        chain.setStatus(passSign ? GenReleaseChain.STATUS_SIGNED : GenReleaseChain.STATUS_REJECTED);
        chain.setLastMsg(passSign ? "签名完成：同意出厂" : "签名驳回：" + nz(dto.getOpinion()));
        chainMapper.updateById(chain);
        return signatureId == null ? 0L : signatureId;
    }

    // ==================== 内部工具 ====================

    private GenReleaseChain requireChain(Long id) {
        GenReleaseChain chain = chainMapper.selectById(id);
        if (chain == null) throw new BusinessException(404, "交付链不存在: " + id);
        return chain;
    }

    /** 终态禁改：SIGNED / REJECTED */
    private void assertNotTerminal(GenReleaseChain chain, String action) {
        if (GenReleaseChain.STATUS_SIGNED.equals(chain.getStatus())
                || GenReleaseChain.STATUS_REJECTED.equals(chain.getStatus())) {
            throw new BusinessException(400, "链已终态(" + chain.getStatus() + ")，不可执行「" + action + "」");
        }
    }

    private ReleaseChainVO toChainVO(GenReleaseChain c) {
        ReleaseChainVO vo = new ReleaseChainVO();
        vo.setId(c.getId());
        vo.setProjectId(c.getProjectId());
        vo.setPipelineId(c.getPipelineId());
        vo.setChainName(c.getChainName());
        vo.setTableIds(c.getTableIds());
        vo.setStatus(c.getStatus());
        vo.setGateReportId(c.getGateReportId());
        vo.setGateStatus(c.getGateStatus());
        vo.setBlockerCount(c.getBlockerCount());
        vo.setInspectTaskId(c.getInspectTaskId());
        vo.setInspectStatus(c.getInspectStatus());
        vo.setSignatureId(c.getSignatureId());
        vo.setSignConclusion(c.getSignConclusion());
        vo.setSignBy(c.getSignBy());
        vo.setGateTime(fmt(c.getGateTime()));
        vo.setInspectTime(fmt(c.getInspectTime()));
        vo.setSignTime(fmt(c.getSignTime()));
        vo.setLastMsg(c.getLastMsg());
        vo.setCreateTime(fmt(c.getCreateTime()));
        return vo;
    }

    private ReleaseChainVO.GateSummary gateSummary(Long reportId) {
        if (reportId == null) return null;
        GenQualityReport r = qualityReportMapper.selectById(reportId);
        if (r == null) return null;
        ReleaseChainVO.GateSummary s = new ReleaseChainVO.GateSummary();
        s.setReportId(r.getId());
        s.setStatus(r.getStatus());
        s.setBlocked(r.getBlocked());
        s.setBlockerCount(r.getBlockerCount());
        s.setWarnCount(r.getWarnCount());
        s.setIssueCount(r.getIssueCount());
        s.setFileCount(r.getFileCount());
        s.setEngine(r.getEngine());
        s.setMessage(r.getMessage());
        s.setElapsedMs(r.getElapsedMs());
        return s;
    }

    private ReleaseChainVO.InspectSummary inspectSummary(Long taskId) {
        if (taskId == null) return null;
        GenInspectTask t = inspectTaskMapper.selectById(taskId);
        if (t == null) return null;
        ReleaseChainVO.InspectSummary s = new ReleaseChainVO.InspectSummary();
        s.setTaskId(t.getId());
        s.setTaskName(t.getTaskName());
        s.setBaseUrl(t.getBaseUrl());
        s.setStatus(t.getStatus());
        s.setPageTotal(t.getPageTotal());
        s.setPagePass(t.getPagePass());
        s.setPageFail(t.getPageFail());
        s.setConsoleErr(t.getConsoleErr());
        s.setEmptyTable(t.getEmptyTable());
        s.setVisualBreak(t.getVisualBreak());
        s.setConclusion(t.getConclusion());
        s.setSignBy(t.getSignBy());
        s.setSignTime(fmt(t.getSignTime()));
        return s;
    }

    private ReleaseChainVO.SignatureSummary signatureSummary(Long signatureId) {
        if (signatureId == null) return null;
        GenInspectSignature sig = signatureMapper.selectById(signatureId);
        if (sig == null) return null;
        ReleaseChainVO.SignatureSummary s = new ReleaseChainVO.SignatureSummary();
        s.setSignatureId(sig.getId());
        s.setTaskId(sig.getTaskId());
        s.setConclusion(sig.getConclusion());
        s.setOpinion(sig.getOpinion());
        s.setSignBy(sig.getSignBy());
        s.setSignTime(fmt(sig.getSignTime()));
        return s;
    }

    private List<Long> parseIds(String csv) {
        if (!StringUtils.hasText(csv)) return new ArrayList<>();
        return Arrays.stream(csv.split(","))
                .map(String::trim).filter(s -> !s.isEmpty())
                .map(Long::valueOf).collect(Collectors.toList());
    }

    private String joinIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) return "";
        return ids.stream().map(String::valueOf).collect(Collectors.joining(","));
    }

    private String fmt(LocalDateTime t) {
        return t == null ? "" : DTF.format(t);
    }

    private int n(Integer v) {
        return v == null ? 0 : v;
    }

    private String nz(String s) {
        return s == null ? "" : s;
    }
}
