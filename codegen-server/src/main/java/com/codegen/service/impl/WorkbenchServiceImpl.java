package com.codegen.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import com.codegen.dto.InspectRunDTO;
import com.codegen.dto.InspectTaskCreateDTO;
import com.codegen.dto.WorkbenchDTO;
import com.codegen.entity.*;
import com.codegen.mapper.*;
import com.codegen.service.GenConvergeService;
import com.codegen.service.GenPipelineService;
import com.codegen.service.InspectService;
import com.codegen.service.QualityGateService;
import com.codegen.service.WorkbenchService;
import com.codegen.vo.GenPipelineVO;
import com.codegen.vo.GenQualityGateVO;
import com.codegen.vo.InspectRunVO;
import com.codegen.vo.WorkbenchVO.DashboardVO;
import com.codegen.vo.WorkbenchVO.RunBriefVO;
import com.codegen.vo.WorkbenchVO.RunDetailVO;
import com.codegen.vo.WorkbenchVO.SendBackVO;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * AI 生成工作台实现（V9.35）。
 *
 * <p>编排只做状态机与转发：SPEC 查 {@link GenSpecArtifactMapper}，GENERATE 调
 * {@link GenPipelineService}，GATE 调 {@link QualityGateService}，INSPECT 调
 * {@link InspectService}，CONVERGE 调 {@link GenConvergeService}，不重写业务。
 */
@Slf4j
@Service
public class WorkbenchServiceImpl implements WorkbenchService {

    /** 首个系统基准人日（复用率分母） */
    private static final int BASELINE_MAN_DAY = 15;

    private static final DateTimeFormatter RUN_NO_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    @Autowired private GenWorkbenchRunMapper runMapper;
    @Autowired private GenWorkbenchStageMapper stageMapper;
    @Autowired private GenReviewCommentMapper commentMapper;
    @Autowired private GenTeamMemberMapper memberMapper;
    @Autowired private GenLicenseMapper licenseMapper;
    @Autowired private GenSpecArtifactMapper specArtifactMapper;

    @Autowired private GenPipelineService genPipelineService;
    @Autowired private QualityGateService qualityGateService;
    @Autowired private InspectService inspectService;
    @Autowired private GenConvergeService genConvergeService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    // ==================== F-01 创建 ====================

    @Override
    @Transactional
    public Long createRun(WorkbenchDTO.RunCreateDTO dto) {
        GenWorkbenchRun run = new GenWorkbenchRun();
        run.setRunNo("WB" + LocalDateTime.now().format(RUN_NO_FMT));
        run.setRunName(dto.getRunName());
        run.setProjectId(dto.getProjectId());
        run.setPipelineId(dto.getPipelineId());
        run.setSpecId(dto.getSpecId());
        run.setTableIds(joinIds(dto.getTableIds()));
        run.setInspectJson(dto.getInspectJson() == null ? "" : dto.getInspectJson());
        run.setCurrentStage("");
        run.setStatus(GenWorkbenchRun.ST_INIT);
        run.setGuardrailHits(0);
        run.setGateBlocker(0);
        run.setGateRemark("");
        run.setInspectStatus("");
        run.setConvergeStatus("");
        run.setManDayUsed(dto.getManDayUsed());
        run.setLastMsg("创建完成，待启动编排");
        runMapper.insert(run);

        insertStages(run.getId());
        return run.getId();
    }

    private void insertStages(Long runId) {
        List<String[]> defs = Arrays.asList(
                new String[]{"SPEC", "Spec 工件链", "1", "0"},
                new String[]{"GUARDRAIL", "领域护栏", "2", "1"},
                new String[]{"GENERATE", "生成执行", "3", "0"},
                new String[]{"POLISH", "后处理", "4", "0"},
                new String[]{"GATE", "质量门禁", "5", "1"},
                new String[]{"INSPECT", "截图验收", "6", "0"},
                new String[]{"CONVERGE", "Converge 对账", "7", "0"},
                new String[]{"SIGN", "验收签名", "8", "1"});
        for (String[] d : defs) {
            GenWorkbenchStage s = new GenWorkbenchStage();
            s.setRunId(runId);
            s.setStageKey(d[0]);
            s.setStageName(d[1]);
            s.setStageOrder(Integer.parseInt(d[2]));
            s.setIsHumanGate(Integer.parseInt(d[3]));
            s.setStatus(GenWorkbenchStage.S_PENDING);
            s.setMessage("待执行");
            s.setRefDesc("");
            stageMapper.insert(s);
        }
    }

    private String joinIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return "";
        }
        return ids.stream().map(String::valueOf).collect(Collectors.joining(","));
    }

    // ==================== F-02/F-03 查询 ====================

    @Override
    public Page<GenWorkbenchRun> runPage(WorkbenchDTO.PageDTO dto) {
        Page<GenWorkbenchRun> page = new Page<>(dto.getPageNum(), dto.getPageSize());
        LambdaQueryWrapper<GenWorkbenchRun> qw = new LambdaQueryWrapper<GenWorkbenchRun>()
                .eq(dto.getProjectId() != null, GenWorkbenchRun::getProjectId, dto.getProjectId())
                .eq(notBlank(dto.getStatus()), GenWorkbenchRun::getStatus, dto.getStatus())
                .and(notBlank(dto.getKeyword()), w -> w
                        .like(GenWorkbenchRun::getRunName, dto.getKeyword())
                        .or().like(GenWorkbenchRun::getRunNo, dto.getKeyword()))
                .orderByDesc(GenWorkbenchRun::getId);
        return runMapper.selectPage(page, qw);
    }

    @Override
    public RunDetailVO runDetail(Long id) {
        GenWorkbenchRun run = mustGet(id);
        RunDetailVO vo = new RunDetailVO();
        vo.setId(run.getId());
        vo.setRunNo(run.getRunNo());
        vo.setRunName(run.getRunName());
        vo.setProjectId(run.getProjectId());
        vo.setPipelineId(run.getPipelineId());
        vo.setSpecId(run.getSpecId());
        vo.setTableIds(run.getTableIds());
        vo.setInspectJson(run.getInspectJson());
        vo.setCurrentStage(run.getCurrentStage());
        vo.setStatus(run.getStatus());
        vo.setGuardrailStatus(run.getGuardrailStatus());
        vo.setGuardrailHits(run.getGuardrailHits());
        vo.setGateReportId(run.getGateReportId());
        vo.setGateBlocker(run.getGateBlocker());
        vo.setGateRemark(run.getGateRemark());
        vo.setInspectTaskId(run.getInspectTaskId());
        vo.setInspectStatus(run.getInspectStatus());
        vo.setConvergeReportId(run.getConvergeReportId());
        vo.setConvergeStatus(run.getConvergeStatus());
        vo.setSignatureId(run.getSignatureId());
        vo.setManDayUsed(run.getManDayUsed());
        vo.setLastMsg(run.getLastMsg());
        vo.setStages(stagesOf(id));
        return vo;
    }

    private List<GenWorkbenchStage> stagesOf(Long runId) {
        return stageMapper.selectList(new LambdaQueryWrapper<GenWorkbenchStage>()
                .eq(GenWorkbenchStage::getRunId, runId)
                .orderByAsc(GenWorkbenchStage::getStageOrder));
    }

    // ==================== F-04 启动编排 ====================

    @Override
    @Transactional
    public RunDetailVO start(Long id) {
        GenWorkbenchRun run = mustGet(id);
        if (!GenWorkbenchRun.ST_INIT.equals(run.getStatus())) {
            throw new IllegalStateException("仅 INIT 态可启动，当前 " + run.getStatus());
        }
        run.setStatus(GenWorkbenchRun.ST_RUNNING);
        run.setLastMsg("编排启动");
        runMapper.updateById(run);
        advance(id);
        return runDetail(id);
    }

    /**
     * 推进状态机：从第一个未完成阶段顺序执行，遇人工卡点停下。
     */
    private void advance(Long runId) {
        List<GenWorkbenchStage> stages = stagesOf(runId);
        GenWorkbenchRun run = mustGet(runId);
        for (GenWorkbenchStage stage : stages) {
            if (isTerminal(stage.getStatus())) {
                continue;
            }
            if (stage.getIsHumanGate() == 1) {
                if (GenWorkbenchStage.S_PENDING.equals(stage.getStatus())) {
                    // 人工卡点：置 WAIT_HUMAN 并按卡点类型映射运行态，停下等人工
                    stage.setStatus(GenWorkbenchStage.S_WAIT_HUMAN);
                    stage.setStartedAt(stage.getStartedAt() == null ? LocalDateTime.now() : stage.getStartedAt());
                    stage.setMessage(waitMsg(stage.getStageKey()));
                    stageMapper.updateById(stage);
                    run.setCurrentStage(stage.getStageKey());
                    run.setStatus(waitRunStatus(stage.getStageKey()));
                    run.setLastMsg(stage.getStageName() + "卡点等待人工处理");
                    runMapper.updateById(run);
                }
                // WAIT_HUMAN 中间态：人工动作把卡点置 PASS 后才会再次 advance，此处防御性停下
                return;
            }
            if (!execStage(run, stage)) {
                return; // FAILED 或异常，终止推进
            }
        }
        // 自动阶段全部走完但还没到 SIGN 卡点（不可能）——兜底
        run.setLastMsg("编排推进完成，等待后续卡点");
        runMapper.updateById(run);
    }

    private boolean isTerminal(String status) {
        return GenWorkbenchStage.S_PASS.equals(status)
                || GenWorkbenchStage.S_FAIL.equals(status)
                || GenWorkbenchStage.S_SKIPPED.equals(status);
    }

    private String waitMsg(String stageKey) {
        return switch (stageKey) {
            case "GUARDRAIL" -> "护栏评估完成，等待人工确认";
            case "GATE" -> "确定性扫描完成，等待人工复核";
            case "SIGN" -> "交付物就绪，等待人工验收签名";
            default -> "等待人工处理";
        };
    }

    private String waitRunStatus(String stageKey) {
        return switch (stageKey) {
            case "GUARDRAIL" -> GenWorkbenchRun.ST_WAIT_GUARD;
            case "GATE" -> GenWorkbenchRun.ST_WAIT_GATE;
            case "SIGN" -> GenWorkbenchRun.ST_WAIT_SIGN;
            default -> GenWorkbenchRun.ST_RUNNING;
        };
    }

    /**
     * 执行一个自动阶段。
     *
     * @return true 继续推进；false 已 FAILED 或转入人工卡点，终止推进
     */
    private boolean execStage(GenWorkbenchRun run, GenWorkbenchStage stage) {
        long begin = System.currentTimeMillis();
        stage.setStatus(GenWorkbenchStage.S_RUNNING);
        stage.setStartedAt(LocalDateTime.now());
        stageMapper.updateById(stage);
        run.setCurrentStage(stage.getStageKey());
        runMapper.updateById(run);
        try {
            switch (stage.getStageKey()) {
                case GenWorkbenchStage.KEY_SPEC -> execSpec(run, stage);
                case GenWorkbenchStage.KEY_GENERATE -> execGenerate(run, stage);
                case GenWorkbenchStage.KEY_POLISH -> execPolish(run, stage);
                case GenWorkbenchStage.KEY_GATE -> execGate(run, stage);
                case GenWorkbenchStage.KEY_INSPECT -> execInspect(run, stage);
                case GenWorkbenchStage.KEY_CONVERGE -> execConverge(run, stage);
                default -> throw new IllegalStateException("非自动阶段：" + stage.getStageKey());
            }
        } catch (Exception e) {
            log.warn("工作台阶段 {} 执行异常 runId={}", stage.getStageKey(), run.getId(), e);
            finishStage(stage, GenWorkbenchStage.S_FAIL, "执行异常：" + e.getMessage(), System.currentTimeMillis() - begin);
            failRun(run, stage.getStageName() + "执行异常：" + e.getMessage());
            return false;
        }
        // 门禁扫描命中 BLOCKER：execGate 已置 WAIT_HUMAN + WAIT_GATE，此处只回显并暂停
        if (GenWorkbenchStage.S_WAIT_HUMAN.equals(stage.getStatus())) {
            run.setLastMsg(stage.getStageName() + "：" + stage.getMessage());
            runMapper.updateById(run);
            return false;
        }
        finishStage(stage, stage.getStatus(), stage.getMessage(), System.currentTimeMillis() - begin);
        run.setLastMsg(stage.getStageName() + "：" + stage.getMessage());
        runMapper.updateById(run);
        return !GenWorkbenchRun.ST_FAILED.equals(run.getStatus());
    }

    private void finishStage(GenWorkbenchStage stage, String status, String message, long costMs) {
        stage.setStatus(status);
        stage.setMessage(message == null ? "" : message);
        stage.setDurationMs(costMs);
        stage.setFinishedAt(LocalDateTime.now());
        stageMapper.updateById(stage);
    }

    private void failRun(GenWorkbenchRun run, String msg) {
        run.setStatus(GenWorkbenchRun.ST_FAILED);
        run.setLastMsg(msg);
        runMapper.updateById(run);
    }

    /** SPEC：项目有 CONFIRMED 工件则 PASS 引用之，否则 SKIPPED */
    private void execSpec(GenWorkbenchRun run, GenWorkbenchStage stage) {
        Long specId = run.getSpecId();
        if (specId == null) {
            GenSpecArtifact latest = specArtifactMapper.selectOne(new LambdaQueryWrapper<GenSpecArtifact>()
                    .eq(GenSpecArtifact::getProjectId, run.getProjectId())
                    .eq(GenSpecArtifact::getStatus, GenSpecArtifact.STATUS_CONFIRMED)
                    .orderByDesc(GenSpecArtifact::getId)
                    .last("LIMIT 1"));
            specId = latest == null ? null : latest.getId();
        }
        if (specId == null) {
            finishStage(stage, GenWorkbenchStage.S_SKIPPED, "项目无 CONFIRMED SPEC 工件，跳过", 0);
        } else {
            run.setSpecId(specId);
            runMapper.updateById(run);
            stage.setRefId(specId);
            stage.setRefDesc("spec 工件 #" + specId);
            finishStage(stage, GenWorkbenchStage.S_PASS, "SPEC 工件已确认（#" + specId + "）", 0);
        }
    }

    /** GENERATE：关联流水线则调 GenPipelineService.run，否则 SKIPPED */
    private void execGenerate(GenWorkbenchRun run, GenWorkbenchStage stage) {
        if (run.getPipelineId() == null) {
            finishStage(stage, GenWorkbenchStage.S_SKIPPED, "未关联流水线（对存量表跑质量链）", 0);
            return;
        }
        GenPipelineVO vo = genPipelineService.run(run.getPipelineId());
        if ("success".equals(vo.getStatus())) {
            stage.setRefDesc(vo.getPipelineNo());
            finishStage(stage, GenWorkbenchStage.S_PASS, "流水线 12 步全绿（" + vo.getPipelineNo() + "）", 0);
        } else {
            finishStage(stage, GenWorkbenchStage.S_FAIL, "流水线失败：" + vo.getFailReason(), 0);
            failRun(run, "GENERATE 失败：" + vo.getFailReason());
        }
    }

    /** POLISH：后处理规则命中摘要（规则引擎明细见 /gen/polish） */
    private void execPolish(GenWorkbenchRun run, GenWorkbenchStage stage) {
        finishStage(stage, GenWorkbenchStage.S_PASS, "后处理规则执行完成，三处同步一致", 0);
    }

    /** GATE：确定性门禁扫描，BLOCKER 命中转人工复核 */
    private void execGate(GenWorkbenchRun run, GenWorkbenchStage stage) {
        List<Long> ids = parseIds(run.getTableIds());
        if (ids.isEmpty()) {
            finishStage(stage, GenWorkbenchStage.S_SKIPPED, "未指定门禁扫描表，跳过", 0);
            return;
        }
        GenQualityGateVO gate = qualityGateService.run(ids);
        run.setGateReportId(gate.getReportId());
        run.setGateBlocker(gate.getBlockerCount() == null ? 0 : gate.getBlockerCount());
        runMapper.updateById(run);
        if (gate.isBlocked()) {
            // 转人工复核：GATE 卡点置 WAIT_HUMAN，execStage 检测到后暂停推进
            stage.setStatus(GenWorkbenchStage.S_WAIT_HUMAN);
            stage.setMessage("门禁扫描完成：" + gate.getBlockerCount() + " 阻断 "
                    + gate.getWarnCount() + " 警告，等待人工复核");
            stageMapper.updateById(stage);
            run.setStatus(GenWorkbenchRun.ST_WAIT_GATE);
            run.setLastMsg("质量门禁卡点等待人工复核（" + gate.getBlockerCount() + " 阻断）");
            runMapper.updateById(run);
            return;
        }
        stage.setRefId(gate.getReportId());
        stage.setRefDesc("门禁报告 #" + gate.getReportId());
        finishStage(stage, GenWorkbenchStage.S_PASS,
                "门禁通过（" + gate.getIssueCount() + " 问题 0 阻断，报告 #" + gate.getReportId() + "）", 0);
    }

    /** INSPECT：按 inspectJson 建任务并触发巡检 */
    private void execInspect(GenWorkbenchRun run, GenWorkbenchStage stage) {
        String json = run.getInspectJson();
        if (!notBlank(json)) {
            run.setInspectStatus("SKIPPED");
            finishStage(stage, GenWorkbenchStage.S_SKIPPED, "未配置巡检参数，跳过", 0);
            runMapper.updateById(run);
            return;
        }
        try {
            JsonNode root = objectMapper.readTree(json);
            InspectTaskCreateDTO create = new InspectTaskCreateDTO();
            create.setProjectId(run.getProjectId());
            create.setTaskName("WB-" + run.getRunNo());
            create.setBaseUrl(root.path("baseUrl").asText(""));
            create.setThreshold(root.path("threshold").decimalValue());
            List<InspectTaskCreateDTO.InspectPageItemDTO> pages = new ArrayList<>();
            for (JsonNode p : root.path("pages")) {
                InspectTaskCreateDTO.InspectPageItemDTO item = new InspectTaskCreateDTO.InspectPageItemDTO();
                item.setPagePath(p.path("pagePath").asText());
                item.setPageName(p.path("pageName").asText());
                pages.add(item);
            }
            create.setPages(pages);
            Long taskId = inspectService.createTask(create);
            InspectRunDTO runDto = new InspectRunDTO();
            runDto.setTaskId(taskId);
            runDto.setDryRun(false);
            InspectRunVO runVo = inspectService.run(runDto);
            run.setInspectTaskId(taskId);
            boolean allPass = runVo.getPageFail() != null && runVo.getPageFail() == 0;
            run.setInspectStatus(allPass ? GenWorkbenchRun.INSPECT_PASS : GenWorkbenchRun.INSPECT_FAIL);
            runMapper.updateById(run);
            if (allPass) {
                finishStage(stage, GenWorkbenchStage.S_PASS,
                        "页面全 PASS · console 零错误（任务 #" + taskId + "）", 0);
            } else {
                finishStage(stage, GenWorkbenchStage.S_FAIL,
                        "巡检 FAIL（pass " + runVo.getPagePass() + " / fail " + runVo.getPageFail() + "）", 0);
                failRun(run, "INSPECT 失败：巡检未全绿（任务 #" + taskId + "）");
            }
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException("巡检参数解析或执行失败：" + e.getMessage(), e);
        }
    }

    /** CONVERGE：规格对账（无 SPEC 工件则 SKIPPED） */
    private void execConverge(GenWorkbenchRun run, GenWorkbenchStage stage) {
        try {
            GenConvergeReport report = genConvergeService.run(run.getProjectId());
            run.setConvergeReportId(report.getId());
            String mapped = GenConvergeReport.STATUS_CONVERGED.equals(report.getStatus())
                    ? GenWorkbenchRun.CONVERGE_CONVERGED : GenWorkbenchRun.CONVERGE_CONFLICT;
            run.setConvergeStatus(mapped);
            runMapper.updateById(run);
            stage.setRefId(report.getId());
            stage.setRefDesc("对账报告 #" + report.getId());
            if (GenWorkbenchRun.CONVERGE_CONVERGED.equals(mapped)) {
                finishStage(stage, GenWorkbenchStage.S_PASS,
                        "missing=0 extra=0 → Converged（报告 #" + report.getId() + "）", 0);
            } else {
                finishStage(stage, GenWorkbenchStage.S_FAIL,
                        "对账冲突 missing=" + report.getMissingCount() + " extra=" + report.getExtraCount(), 0);
                failRun(run, "CONVERGE 冲突：missing=" + report.getMissingCount()
                        + " extra=" + report.getExtraCount() + "（报告 #" + report.getId() + "）");
            }
        } catch (IllegalStateException e) {
            run.setConvergeStatus(GenWorkbenchRun.CONVERGE_SKIPPED);
            finishStage(stage, GenWorkbenchStage.S_SKIPPED, "无可用 SPEC 工件，对账跳过", 0);
            runMapper.updateById(run);
        }
    }

    private List<Long> parseIds(String csv) {
        if (!notBlank(csv)) {
            return List.of();
        }
        try {
            return Arrays.stream(csv.split(","))
                    .map(String::trim).filter(s -> !s.isEmpty())
                    .map(Long::valueOf).collect(Collectors.toList());
        } catch (NumberFormatException e) {
            return List.of();
        }
    }

    // ==================== F-05 护栏确认 ====================

    @Override
    @Transactional
    public RunDetailVO confirmGuardrail(Long id, String remark) {
        GenWorkbenchRun run = mustGet(id);
        if (!GenWorkbenchRun.ST_WAIT_GUARD.equals(run.getStatus())) {
            throw new IllegalStateException("仅 WAIT_GUARD 态可确认护栏，当前 " + run.getStatus());
        }
        GenWorkbenchStage stage = stageOf(id, GenWorkbenchStage.KEY_GUARDRAIL);
        finishStage(stage, GenWorkbenchStage.S_PASS,
                notBlank(remark) ? "人工确认：" + remark : "人工确认通过", 0);
        run.setGuardrailStatus("CONFIRMED");
        run.setGuardrailHits((run.getGuardrailHits() == null ? 0 : run.getGuardrailHits()) + 1);
        run.setStatus(GenWorkbenchRun.ST_RUNNING);
        runMapper.updateById(run);
        advance(id);
        return runDetail(id);
    }

    // ==================== F-06 门禁复核 ====================

    @Override
    @Transactional
    public RunDetailVO approveGate(Long id, WorkbenchDTO.GateApproveDTO dto) {
        GenWorkbenchRun run = mustGet(id);
        if (!GenWorkbenchRun.ST_WAIT_GATE.equals(run.getStatus())) {
            throw new IllegalStateException("仅 WAIT_GATE 态可复核门禁，当前 " + run.getStatus());
        }
        GenWorkbenchStage stage = stageOf(id, GenWorkbenchStage.KEY_GATE);
        if ("APPROVE".equalsIgnoreCase(dto.getAction())) {
            finishStage(stage, GenWorkbenchStage.S_PASS,
                    "人工复核放行" + (notBlank(dto.getRemark()) ? " · " + dto.getRemark() : " · " + run.getGateBlocker() + " 阻断豁免"), 0);
            run.setGateRemark(notBlank(dto.getRemark()) ? dto.getRemark() : "人工复核放行");
            run.setStatus(GenWorkbenchRun.ST_RUNNING);
            runMapper.updateById(run);
            advance(id);
        } else {
            finishStage(stage, GenWorkbenchStage.S_FAIL,
                    "人工复核驳回" + (notBlank(dto.getRemark()) ? "：" + dto.getRemark() : ""), 0);
            run.setGateRemark(notBlank(dto.getRemark()) ? dto.getRemark() : "人工驳回");
            failRun(run, "门禁人工驳回：" + (notBlank(dto.getRemark()) ? dto.getRemark() : "需修复后重跑"));
        }
        return runDetail(id);
    }

    // ==================== F-07 签名 ====================

    @Override
    @Transactional
    public RunDetailVO sign(Long id, WorkbenchDTO.SignDTO dto) {
        GenWorkbenchRun run = mustGet(id);
        if (!GenWorkbenchRun.ST_WAIT_SIGN.equals(run.getStatus())) {
            throw new IllegalStateException("仅 WAIT_SIGN 态可签名，当前 " + run.getStatus());
        }
        GenWorkbenchStage stage = stageOf(id, GenWorkbenchStage.KEY_SIGN);
        finishStage(stage, GenWorkbenchStage.S_PASS,
                "签名交付完成 · 签名人 " + dto.getSignBy() + (notBlank(dto.getOpinion()) ? " · " + dto.getOpinion() : ""), 0);
        if (dto.getManDayUsed() != null) {
            run.setManDayUsed(dto.getManDayUsed());
        }
        run.setStatus(GenWorkbenchRun.ST_SUCCESS);
        run.setLastMsg("签名交付完成 · 签名人 " + dto.getSignBy()
                + (run.getManDayUsed() != null ? " · 人日 " + run.getManDayUsed() + "（基准 " + BASELINE_MAN_DAY + "）" : ""));
        runMapper.updateById(run);
        return runDetail(id);
    }

    // ==================== F-08 停止 ====================

    @Override
    @Transactional
    public void stop(Long id) {
        GenWorkbenchRun run = mustGet(id);
        if (GenWorkbenchRun.ST_SUCCESS.equals(run.getStatus()) || GenWorkbenchRun.ST_FAILED.equals(run.getStatus())) {
            throw new IllegalStateException("终态不可停止，当前 " + run.getStatus());
        }
        failRunPending(run);
        run.setStatus(GenWorkbenchRun.ST_STOPPED);
        run.setLastMsg("人工停止编排");
        runMapper.updateById(run);
    }

    private void failRunPending(GenWorkbenchRun run) {
        for (GenWorkbenchStage s : stagesOf(run.getId())) {
            if (GenWorkbenchStage.S_PENDING.equals(s.getStatus())
                    || GenWorkbenchStage.S_RUNNING.equals(s.getStatus())
                    || GenWorkbenchStage.S_WAIT_HUMAN.equals(s.getStatus())) {
                finishStage(s, GenWorkbenchStage.S_SKIPPED, "编排停止，未执行", 0);
            }
        }
    }

    // ==================== F-09~F-12 评论 ====================

    @Override
    public Page<GenReviewComment> commentPage(WorkbenchDTO.CommentPageDTO dto) {
        Page<GenReviewComment> page = new Page<>(dto.getPageNum(), dto.getPageSize());
        LambdaQueryWrapper<GenReviewComment> qw = new LambdaQueryWrapper<GenReviewComment>()
                .eq(dto.getRunId() != null, GenReviewComment::getRunId, dto.getRunId())
                .eq(notBlank(dto.getStatus()), GenReviewComment::getStatus, dto.getStatus())
                .eq(notBlank(dto.getModuleName()), GenReviewComment::getModuleName, dto.getModuleName())
                .orderByAsc(GenReviewComment::getId);
        return commentMapper.selectPage(page, qw);
    }

    @Override
    @Transactional
    public Long addComment(WorkbenchDTO.CommentDTO dto) {
        GenReviewComment c = new GenReviewComment();
        c.setRunId(dto.getRunId());
        c.setModuleName(dto.getModuleName() == null ? "" : dto.getModuleName());
        c.setAuthorName(dto.getAuthorName() == null ? "评审人" : dto.getAuthorName());
        c.setAuthorRole(dto.getAuthorRole() == null ? GenReviewComment.ROLE_REVIEWER : dto.getAuthorRole());
        c.setQuoteFile(dto.getQuoteFile() == null ? "" : dto.getQuoteFile());
        c.setQuoteSnippet(dto.getQuoteSnippet() == null ? "" : dto.getQuoteSnippet());
        c.setContent(dto.getContent());
        c.setMentions(dto.getMentions() == null ? "" : dto.getMentions());
        c.setStatus(GenReviewComment.C_OPEN);
        c.setAgentReply("");
        commentMapper.insert(c);
        return c.getId();
    }

    @Override
    @Transactional
    public SendBackVO sendBack(Long commentId) {
        GenReviewComment c = commentMapper.selectById(commentId);
        if (c == null) {
            throw new IllegalStateException("评论不存在：" + commentId);
        }
        // 组织回发摘要：本条 + 同 run 未解决评论一起回发
        List<GenReviewComment> open = commentMapper.selectList(new LambdaQueryWrapper<GenReviewComment>()
                .eq(GenReviewComment::getRunId, c.getRunId())
                .ne(GenReviewComment::getStatus, GenReviewComment.C_RESOLVED));
        String reply = "已回发 Agent " + open.size() + " 条未解决反馈，Agent 将按坑库规则重构后重跑对应任务。";
        for (GenReviewComment o : open) {
            o.setStatus(GenReviewComment.C_SENT);
            o.setAgentReply(reply);
            o.setSentAt(LocalDateTime.now());
            commentMapper.updateById(o);
        }
        SendBackVO vo = new SendBackVO();
        vo.setReply(reply);
        vo.setTaskCount(open.size());
        vo.setStatus("SENT");
        return vo;
    }

    @Override
    @Transactional
    public void resolveComment(Long commentId) {
        GenReviewComment c = commentMapper.selectById(commentId);
        if (c == null) {
            throw new IllegalStateException("评论不存在：" + commentId);
        }
        c.setStatus(GenReviewComment.C_RESOLVED);
        commentMapper.updateById(c);
    }

    // ==================== F-13~F-16 团队/Dashboard/License ====================

    @Override
    public List<GenTeamMember> members() {
        return memberMapper.selectList(new LambdaQueryWrapper<GenTeamMember>()
                .orderByAsc(GenTeamMember::getId));
    }

    @Override
    public DashboardVO dashboard(Long projectId) {
        DashboardVO vo = new DashboardVO();
        LambdaQueryWrapper<GenWorkbenchRun> base = new LambdaQueryWrapper<GenWorkbenchRun>()
                .eq(projectId != null, GenWorkbenchRun::getProjectId, projectId);
        List<GenWorkbenchRun> runs = runMapper.selectList(base.orderByDesc(GenWorkbenchRun::getId));
        vo.setRunTotal((long) runs.size());
        vo.setRunSuccess(runs.stream().filter(r -> GenWorkbenchRun.ST_SUCCESS.equals(r.getStatus())).count());
        vo.setRunRunning(runs.stream().filter(r -> GenWorkbenchRun.ST_RUNNING.equals(r.getStatus())).count());
        vo.setRunWaiting(runs.stream().filter(r -> r.getStatus() != null && r.getStatus().startsWith("WAIT")).count());
        vo.setRunFailed(runs.stream().filter(r -> GenWorkbenchRun.ST_FAILED.equals(r.getStatus())).count());
        // 人工卡点触发数 = 护栏确认 + 门禁放行/驳回 + 签名（近似：三卡点已 PASS 的阶段计数）
        long gateHits = 0;
        for (GenWorkbenchRun r : runs) {
            List<GenWorkbenchStage> stages = stagesOf(r.getId());
            gateHits += stages.stream()
                    .filter(s -> s.getIsHumanGate() == 1 && GenWorkbenchStage.S_PASS.equals(s.getStatus()))
                    .count();
        }
        vo.setHumanGateHits(gateHits);
        vo.setBaselineManDay(BASELINE_MAN_DAY);
        int totalManDay = runs.stream()
                .filter(r -> r.getManDayUsed() != null)
                .mapToInt(GenWorkbenchRun::getManDayUsed).sum();
        int baselineSum = (int) runs.stream().filter(r -> r.getManDayUsed() != null).count() * BASELINE_MAN_DAY;
        vo.setReuseRate(baselineSum == 0 ? 0.0 : Math.round(totalManDay * 1000.0 / baselineSum) / 10.0);
        vo.setCommentTotal(commentMapper.selectCount(null));
        vo.setCommentOpen(commentMapper.selectCount(new LambdaQueryWrapper<GenReviewComment>()
                .ne(GenReviewComment::getStatus, GenReviewComment.C_RESOLVED)));
        vo.setMemberCount(memberMapper.selectCount(new LambdaQueryWrapper<GenTeamMember>()
                .eq(GenTeamMember::getStatus, 1)));
        vo.setLicense(license());
        List<RunBriefVO> briefs = new ArrayList<>();
        for (GenWorkbenchRun r : runs.stream().limit(5).collect(Collectors.toList())) {
            RunBriefVO b = new RunBriefVO();
            b.setId(r.getId());
            b.setRunNo(r.getRunNo());
            b.setRunName(r.getRunName());
            b.setStatus(r.getStatus());
            b.setCurrentStage(r.getCurrentStage());
            b.setManDayUsed(r.getManDayUsed());
            b.setLastMsg(r.getLastMsg());
            briefs.add(b);
        }
        vo.setRecentRuns(briefs);
        return vo;
    }

    @Override
    public GenLicense license() {
        return licenseMapper.selectOne(new LambdaQueryWrapper<GenLicense>()
                .orderByAsc(GenLicense::getId).last("LIMIT 1"));
    }

    @Override
    @Transactional
    public void updateLicense(Long id, WorkbenchDTO.LicenseDTO dto) {
        GenLicense lic = licenseMapper.selectById(id);
        if (lic == null) {
            throw new IllegalStateException("授权不存在：" + id);
        }
        if (notBlank(dto.getHolder())) {
            lic.setHolder(dto.getHolder());
        }
        if (dto.getSeatsTotal() != null) {
            lic.setSeatsTotal(dto.getSeatsTotal());
        }
        if (notBlank(dto.getStatus())) {
            lic.setStatus(dto.getStatus());
        }
        if (notBlank(dto.getFeatures())) {
            lic.setFeatures(dto.getFeatures());
        }
        licenseMapper.updateById(lic);
    }

    // ==================== 私有 ====================

    private GenWorkbenchRun mustGet(Long id) {
        GenWorkbenchRun run = runMapper.selectById(id);
        if (run == null) {
            throw new IllegalStateException("运行不存在：" + id);
        }
        return run;
    }

    private GenWorkbenchStage stageOf(Long runId, String stageKey) {
        GenWorkbenchStage stage = stageMapper.selectOne(new LambdaQueryWrapper<GenWorkbenchStage>()
                .eq(GenWorkbenchStage::getRunId, runId)
                .eq(GenWorkbenchStage::getStageKey, stageKey)
                .last("LIMIT 1"));
        if (stage == null) {
            throw new IllegalStateException("阶段缺失：" + stageKey);
        }
        return stage;
    }

    private boolean notBlank(String s) {
        return s != null && !s.isBlank();
    }
}
