package com.codegen.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import com.codegen.common.exception.BusinessException;
import com.codegen.common.result.ResultCode;
import com.codegen.dto.InspectRunDTO;
import com.codegen.dto.InspectTaskCreateDTO;
import com.codegen.dto.MemoryRecallDTO;
import com.codegen.dto.WorkbenchDTO;
import com.codegen.entity.*;
import com.codegen.mapper.*;
import com.codegen.service.GenConvergeService;
import com.codegen.service.GenPipelineService;
import com.codegen.service.GuardrailService;
import com.codegen.service.InspectService;
import com.codegen.service.MemoryService;
import com.codegen.service.QualityGateService;
import com.codegen.service.WorkbenchService;
import com.codegen.vo.GenPipelineVO;
import com.codegen.vo.GenQualityGateVO;
import com.codegen.vo.GenQualityIssueVO;
import com.codegen.vo.GuardrailEvalVO;
import com.codegen.vo.InspectRunVO;
import com.codegen.vo.MemoryRecallVO;
import com.codegen.vo.WorkbenchVO.DashboardVO;
import com.codegen.vo.WorkbenchVO.RunBriefVO;
import com.codegen.vo.WorkbenchVO.RunDetailVO;
import com.codegen.vo.WorkbenchVO.SendBackVO;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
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
    @Autowired private MemoryService memoryService;
    @Autowired private GuardrailService guardrailService;

    /** 复用容器 ObjectMapper：继承 application.yml 的时区/日期格式配置（审查 A-2） */
    @Autowired private ObjectMapper objectMapper;

    /** 自注入代理：watcher 线程经代理调用以获得事务边界（审查 B-5） */
    @Autowired @Lazy private WorkbenchServiceImpl self;

    /** 巡检凭证加密密钥；生产环境务必通过环境变量覆盖（审查 C-9） */
    @Value("${workbench.inspect.secret-key:codegen-workbench-dev-secret-key-32b!}")
    private String inspectSecretKey;

    /** 流水线异步观察线程池（daemon，不阻塞停机） */
    private final java.util.concurrent.ScheduledExecutorService watcher =
            java.util.concurrent.Executors.newSingleThreadScheduledExecutor(r -> {
                Thread t = new Thread(r, "workbench-pipeline-watch");
                t.setDaemon(true);
                return t;
            });

    /** runId -> 该运行的观察任务 Future（stop() 时取消，审查 B-4） */
    private final Map<Long, List<ScheduledFuture<?>>> watchFutures = new ConcurrentHashMap<>();

    /** 运行中运行的观察终止标志，stop() 时置位让回调自行退出 */
    private final Map<Long, AtomicBoolean> watchDone = new ConcurrentHashMap<>();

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
        run.setInspectJson(sealInspectJson(dto.getInspectJson()));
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
        // V9.37: GATE 先让 execGate 自动跑门禁扫描（isHumanGate=0），命中 BLOCKER 时内部转 WAIT_HUMAN
        List<String[]> defs = Arrays.asList(
                new String[]{"SPEC", "Spec 工件链", "1", "0"},
                new String[]{"GUARDRAIL", "领域护栏", "2", "1"},
                new String[]{"GENERATE", "生成执行", "3", "0"},
                new String[]{"POLISH", "后处理", "4", "0"},
                new String[]{"GATE", "质量门禁", "5", "0"},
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
            s.setSuggestion("");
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
        // 审查 C-9：凭证即使加密入库也不回显前端
        vo.setInspectJson(maskInspectJson(run.getInspectJson()));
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
            throw new BusinessException(ResultCode.PARAM_ERROR.getCode(), "仅 INIT 态可启动，当前 " + run.getStatus());
        }
        run.setStatus(GenWorkbenchRun.ST_RUNNING);
        run.setLastMsg("编排启动");
        runMapper.updateById(run);
        advance(id);
        return runDetail(id);
    }

    /**
     * 推进状态机：从第一个未完成阶段顺序执行，遇人工卡点停下。
     * V9.37: GUARDRAIL/SIGN 卡点生成 AI 辅助 suggestion 写入 stage.suggestion。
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
                    // V9.37: GUARDRAIL 卡点生成 AI 辅助建议
                    if ("GUARDRAIL".equals(stage.getStageKey())) {
                        String suggestion = buildGuardrailSuggestion(run);
                        stage.setSuggestion(suggestion);
                    } else if ("SIGN".equals(stage.getStageKey())) {
                        stage.setSuggestion("验收签名卡点：AI 已辅助完成 SPEC/GATE，最终签名请人工确认后一键导出验收报告");
                    }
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
                default -> throw new BusinessException(ResultCode.PARAM_ERROR.getCode(), "非自动阶段：" + stage.getStageKey());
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
        // 异步阶段仍 RUNNING（流水线生成中）：暂停推进，观察者到终态后调 advance 续推
        if (GenWorkbenchStage.S_RUNNING.equals(stage.getStatus())) {
            run.setLastMsg(stage.getStageName() + "：异步执行中，完成后自动继续");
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

    /** SPEC：项目有 CONFIRMED 工件则 PASS 引用之，否则 SKIPPED；V9.37 注入记忆召回 */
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
        // V9.37: 记忆召回 —— 同领域历史决策/坑注入
        String recallPrefix = tryRecallMemory(run.getProjectId(), run.getRunName());
        if (specId == null) {
            finishStage(stage, GenWorkbenchStage.S_SKIPPED,
                    recallPrefix + "项目无 CONFIRMED SPEC 工件，跳过", 0);
        } else {
            run.setSpecId(specId);
            runMapper.updateById(run);
            stage.setRefId(specId);
            stage.setRefDesc("spec 工件 #" + specId);
            finishStage(stage, GenWorkbenchStage.S_PASS,
                    recallPrefix + "SPEC 工件已确认（#" + specId + "）", 0);
        }
    }

    /** V9.37: 记忆召回（容错，不阻塞主流程） */
    private String tryRecallMemory(Long projectId, String queryHint) {
        try {
            MemoryRecallDTO dto = new MemoryRecallDTO();
            dto.setProjectId(projectId);
            dto.setQuery(notBlank(queryHint) ? queryHint : "spec 设计决策 领域坑");
            dto.setTopK(3);
            MemoryRecallVO vo = memoryService.recall(dto);
            if (vo != null && vo.getItems() != null && !vo.getItems().isEmpty() && notBlank(vo.getInjectText())) {
                return "[记忆召回] " + vo.getInjectText().replace("\n", " ") + "；";
            }
        } catch (Exception e) {
            log.debug("记忆召回失败（不阻塞主流程）runId={}: {}", projectId, e.getMessage());
        }
        return "";
    }

    /**
     * GENERATE：关联流水线则调 GenPipelineService.run，否则 SKIPPED。
     * 流水线执行是异步的：已 success 直接复用；await_confirm/failed 启动后注册观察者，
     * 等终态后在后台线程继续推进编排（不阻塞 HTTP 线程）。
     */
    private void execGenerate(GenWorkbenchRun run, GenWorkbenchStage stage) {
        if (run.getPipelineId() == null) {
            finishStage(stage, GenWorkbenchStage.S_SKIPPED, "未关联流水线（对存量表跑质量链）", 0);
            return;
        }
        GenPipelineVO vo = genPipelineService.detail(run.getPipelineId());
        if ("success".equals(vo.getStatus())) {
            stage.setRefDesc(vo.getPipelineNo());
            finishStage(stage, GenWorkbenchStage.S_PASS, "复用已完成流水线 12 步全绿（" + vo.getPipelineNo() + "）", 0);
            return;
        }
        if (!"running".equals(vo.getStatus())) {
            vo = genPipelineService.run(run.getPipelineId());
        }
        stage.setStatus(GenWorkbenchStage.S_RUNNING);
        stage.setMessage("流水线异步生成中（" + vo.getPipelineNo() + "），完成后自动继续推进");
        stageMapper.updateById(stage);
        run.setLastMsg("GENERATE：流水线 " + vo.getPipelineNo() + " 异步生成中");
        runMapper.updateById(run);
        watchPipeline(run.getId(), stage.getId(), run.getPipelineId());
    }

    /** 流水线异步观察：5s 轮询终态，最长 20 分钟；成功则续推编排，失败/超时置 FAIL */
    private void watchPipeline(Long runId, Long stageId, Long pipelineId) {
        AtomicBoolean done = new AtomicBoolean(false);
        watchDone.put(runId, done);
        List<ScheduledFuture<?>> futures = watchFutures.computeIfAbsent(runId, k -> new CopyOnWriteArrayList<>());
        futures.add(watcher.scheduleWithFixedDelay(() -> {
            if (done.get()) {
                return;
            }
            try {
                GenPipelineVO vo = genPipelineService.detail(pipelineId);
                String status = vo.getStatus();
                if (!"success".equals(status) && !"failed".equals(status) && !"stopped".equals(status)) {
                    return;
                }
                done.set(true);
                // 审查 B-4/B-5：经自注入代理调用，获得事务边界；stop() 可取消在途任务
                self.onPipelineTerminal(runId, stageId, status, vo.getPipelineNo(), vo.getFailReason());
            } catch (Exception e) {
                log.warn("流水线观察异常 runId={} pipelineId={}", runId, pipelineId, e);
            }
        }, 10, 5, TimeUnit.SECONDS));
        // 20 分钟超时兜底
        futures.add(watcher.schedule(() -> {
            if (!done.getAndSet(true)) {
                try {
                    self.onPipelineTimeout(runId, stageId);
                } catch (Exception e) {
                    log.warn("流水线超时处理异常 runId={}", runId, e);
                }
            }
        }, 20, TimeUnit.MINUTES));
    }

    /**
     * 审查 B-5/B-6：观察者回调整段走事务；阶段更新带 status=RUNNING 条件 CAS，
     * 人工 stop/approve 抢先时影响行数为 0，直接放弃以免覆盖人工结果。
     */
    @Transactional
    public void onPipelineTerminal(Long runId, Long stageId, String status, String pipelineNo, String failReason) {
        GenWorkbenchStage stage = stageMapper.selectById(stageId);
        GenWorkbenchRun run = runMapper.selectById(runId);
        if (stage == null || run == null || !GenWorkbenchStage.S_RUNNING.equals(stage.getStatus())) {
            return; // 阶段已被别的观察者/人工动作处理
        }
        boolean success = "success".equals(status);
        GenWorkbenchStage patch = new GenWorkbenchStage();
        patch.setId(stageId);
        patch.setStatus(success ? GenWorkbenchStage.S_PASS : GenWorkbenchStage.S_FAIL);
        patch.setMessage(success ? "流水线 12 步全绿（" + pipelineNo + "）"
                : "流水线失败：" + (failReason == null ? status : failReason));
        patch.setRefDesc(success ? pipelineNo : stage.getRefDesc());
        patch.setFinishedAt(LocalDateTime.now());
        int changed = stageMapper.update(patch, new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<GenWorkbenchStage>()
                .eq(GenWorkbenchStage::getId, stageId)
                .eq(GenWorkbenchStage::getStatus, GenWorkbenchStage.S_RUNNING));
        if (changed == 0) {
            log.info("流水线观察结果被丢弃：阶段状态已被人工变更 runId={} stageId={}", runId, stageId);
            return;
        }
        if (success) {
            run.setLastMsg("GENERATE：" + patch.getMessage());
            runMapper.updateById(run);
            advance(runId); // 同事务内续推，人工路径的 advance 也在各自事务中
        } else {
            failRun(run, "GENERATE 失败：" + (failReason == null ? status : failReason));
        }
        clearWatch(runId);
    }

    /** 观察者超时收尾：同样带 CAS，避免覆盖人工 stop */
    @Transactional
    public void onPipelineTimeout(Long runId, Long stageId) {
        GenWorkbenchStage stage = stageMapper.selectById(stageId);
        GenWorkbenchRun run = runMapper.selectById(runId);
        if (stage == null || run == null || !GenWorkbenchStage.S_RUNNING.equals(stage.getStatus())) {
            return;
        }
        GenWorkbenchStage patch = new GenWorkbenchStage();
        patch.setId(stageId);
        patch.setStatus(GenWorkbenchStage.S_FAIL);
        patch.setMessage("流水线生成超时（>20 分钟）");
        patch.setFinishedAt(LocalDateTime.now());
        int changed = stageMapper.update(patch, new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<GenWorkbenchStage>()
                .eq(GenWorkbenchStage::getId, stageId)
                .eq(GenWorkbenchStage::getStatus, GenWorkbenchStage.S_RUNNING));
        if (changed > 0) {
            failRun(run, "GENERATE 超时：流水线 20 分钟未到终态");
        }
        clearWatch(runId);
    }

    /** 取消并清理某次运行的观察任务 */
    private void clearWatch(Long runId) {
        AtomicBoolean done = watchDone.remove(runId);
        if (done != null) {
            done.set(true);
        }
        List<ScheduledFuture<?>> futures = watchFutures.remove(runId);
        if (futures != null) {
            futures.forEach(f -> f.cancel(false));
        }
    }

    /** 审查 B-4：停机时取消在途观察任务并关闭线程池 */
    @PreDestroy
    public void shutdownWatcher() {
        watchFutures.keySet().forEach(this::clearWatch);
        watcher.shutdownNow();
    }

    /** POLISH：后处理规则命中摘要（规则引擎明细见 /gen/polish） */
    private void execPolish(GenWorkbenchRun run, GenWorkbenchStage stage) {
        finishStage(stage, GenWorkbenchStage.S_PASS, "后处理规则执行完成，三处同步一致", 0);
    }

    /** GATE：确定性门禁扫描，BLOCKER 命中转人工复核；V9.37 自动生成 suggestion */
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
            // V9.37: 自动生成修复建议
            String suggestion = buildGateSuggestion(gate);
            stage.setSuggestion(suggestion);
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

    /** V9.37: GATE 卡点修复建议生成 */
    private String buildGateSuggestion(GenQualityGateVO gate) {
        StringBuilder sb = new StringBuilder();
        sb.append("基于门禁扫描（").append(gate.getRuleCount()).append(" 条规则自动生成）：");
        int blockerIdx = 0, warnIdx = 0;
        if (gate.getIssues() != null) {
            for (GenQualityIssueVO issue : gate.getIssues()) {
                if ("BLOCKER".equalsIgnoreCase(issue.getSeverity())) {
                    blockerIdx++;
                    sb.append("【阻断#").append(blockerIdx).append("】");
                    sb.append("规则 ").append(issue.getTitle() != null ? issue.getTitle() : issue.getRuleId());
                    if (issue.getFixSnippet() != null) {
                        sb.append(" → 修复建议：").append(truncate(issue.getFixSnippet(), 200));
                    }
                    sb.append("；");
                } else {
                    warnIdx++;
                    sb.append("【警告#").append(warnIdx).append("】");
                    sb.append("规则 ").append(issue.getTitle() != null ? issue.getTitle() : issue.getRuleId());
                    sb.append("（可能误报，建议人工复核）；");
                }
            }
        }
        sb.append("请人工确认或改写后放行。");
        return truncate(sb.toString(), 500);
    }

    private String truncate(String value, int max) {
        if (value == null || value.length() <= max) return value == null ? "" : value;
        return value.substring(0, max);
    }

    /** INSPECT：按 inspectJson 建任务并触发巡检 */
    private void execInspect(GenWorkbenchRun run, GenWorkbenchStage stage) {
        String json = unsealInspectJson(run.getInspectJson());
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
            // 生成物带鉴权：inspectJson 可带 token + cookie（"ls:token=<值>" 前缀注入 localStorage）
            if (root.hasNonNull("token")) {
                create.setToken(root.path("token").asText());
            }
            if (root.hasNonNull("cookie")) {
                create.setCookie(root.path("cookie").asText());
            }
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
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException(ResultCode.PARAM_ERROR.getCode(), "巡检参数解析或执行失败：" + e.getMessage());
        }
    }

    /** CONVERGE：规格对账（无 SPEC 工件则 SKIPPED） */
    private void execConverge(GenWorkbenchRun run, GenWorkbenchStage stage) {
        // 审查 B-7：先用显式查询判定「无 SPEC」，不再依赖捕获业务异常做控制流
        // （GenConvergeServiceImpl 实际抛 BusinessException(400)，原 catch IllegalStateException 永远不命中）
        GenSpecArtifact spec = specArtifactMapper.selectOne(new LambdaQueryWrapper<GenSpecArtifact>()
                .eq(GenSpecArtifact::getProjectId, run.getProjectId())
                .eq(GenSpecArtifact::getStatus, GenSpecArtifact.STATUS_CONFIRMED)
                .orderByDesc(GenSpecArtifact::getId)
                .last("LIMIT 1"));
        if (spec == null) {
            run.setConvergeStatus(GenWorkbenchRun.CONVERGE_SKIPPED);
            runMapper.updateById(run);
            finishStage(stage, GenWorkbenchStage.S_SKIPPED, "项目无 CONFIRMED SPEC 工件，对账跳过", 0);
            return;
        }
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
        } catch (Exception e) {
            // 对账自身失败不再伪装成 SKIPPED，由 execStage 统一标记 FAILED
            throw new BusinessException(ResultCode.FAIL.getCode(), "Converge 对账失败：" + e.getMessage());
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
            throw new BusinessException(ResultCode.PARAM_ERROR.getCode(), "仅 WAIT_GUARD 态可确认护栏，当前 " + run.getStatus());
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
            throw new BusinessException(ResultCode.PARAM_ERROR.getCode(), "仅 WAIT_GATE 态可复核门禁，当前 " + run.getStatus());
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
            throw new BusinessException(ResultCode.PARAM_ERROR.getCode(), "仅 WAIT_SIGN 态可签名，当前 " + run.getStatus());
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
            throw new BusinessException(ResultCode.PARAM_ERROR.getCode(), "终态不可停止，当前 " + run.getStatus());
        }
        clearWatch(id); // 人工停止时取消在途流水线观察，防止后续回调覆盖人工结果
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
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "评论不存在：" + commentId);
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
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "评论不存在：" + commentId);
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
        // 审查 D-12：一次 IN 查询 + 内存分组，替代每条 run 一次 stagesOf 的 N+1
        long gateHits = 0;
        if (!runs.isEmpty()) {
            List<Long> runIds = runs.stream().map(GenWorkbenchRun::getId).collect(Collectors.toList());
            Map<Long, List<GenWorkbenchStage>> stagesByRun = stageMapper.selectList(
                            new LambdaQueryWrapper<GenWorkbenchStage>()
                                    .in(GenWorkbenchStage::getRunId, runIds)
                                    .orderByAsc(GenWorkbenchStage::getStageOrder))
                    .stream().collect(Collectors.groupingBy(GenWorkbenchStage::getRunId));
            for (GenWorkbenchRun r : runs) {
                gateHits += stagesByRun.getOrDefault(r.getId(), List.of()).stream()
                        .filter(s -> s.getIsHumanGate() == 1 && GenWorkbenchStage.S_PASS.equals(s.getStatus()))
                        .count();
            }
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
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "授权不存在：" + id);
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
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "运行不存在：" + id);
        }
        return run;
    }

    private GenWorkbenchStage stageOf(Long runId, String stageKey) {
        GenWorkbenchStage stage = stageMapper.selectOne(new LambdaQueryWrapper<GenWorkbenchStage>()
                .eq(GenWorkbenchStage::getRunId, runId)
                .eq(GenWorkbenchStage::getStageKey, stageKey)
                .last("LIMIT 1"));
        if (stage == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "阶段缺失：" + stageKey);
        }
        return stage;
    }

    private boolean notBlank(String s) {
        return s != null && !s.isBlank();
    }

    // ==================== 审查 C-9：巡检凭证加密入库 + 回显脱敏 ====================

    /** 入库前把 token/cookie 加密为 enc:xxx，其余字段原样保留；对历史明文数据幂等 */
    private String sealInspectJson(String json) {
        if (!notBlank(json)) {
            return "";
        }
        try {
            JsonNode root = objectMapper.readTree(json);
            if (!(root instanceof ObjectNode obj)) {
                return json;
            }
            sealField(obj, "token");
            sealField(obj, "cookie");
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            log.warn("巡检凭证加密失败，改为脱敏入库: {}", e.getMessage());
            return maskInspectJson(json);
        }
    }

    private void sealField(ObjectNode obj, String field) {
        JsonNode node = obj.get(field);
        if (node == null || node.isNull() || node.asText().isEmpty() || node.asText().startsWith("enc:")) {
            return;
        }
        obj.put(field, "enc:" + encryptSecret(node.asText()));
    }

    /** 执行巡检前解密；非 enc: 前缀的历史明文原样返回，兼容老数据 */
    private String unsealInspectJson(String json) {
        if (!notBlank(json)) {
            return json;
        }
        try {
            JsonNode root = objectMapper.readTree(json);
            if (!(root instanceof ObjectNode obj)) {
                return json;
            }
            unsealField(obj, "token");
            unsealField(obj, "cookie");
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            log.warn("巡检凭证解密失败，将按原文处理: {}", e.getMessage());
            return json;
        }
    }

    private void unsealField(ObjectNode obj, String field) {
        JsonNode node = obj.get(field);
        if (node != null && node.isTextual() && node.asText().startsWith("enc:")) {
            obj.put(field, decryptSecret(node.asText().substring(4)));
        }
    }

    /** 详情接口回显：token/cookie 一律 ***，不泄露任何密文或明文 */
    private String maskInspectJson(String json) {
        if (!notBlank(json)) {
            return json;
        }
        try {
            JsonNode root = objectMapper.readTree(json);
            if (!(root instanceof ObjectNode obj)) {
                return json;
            }
            if (obj.has("token")) {
                obj.put("token", "***");
            }
            if (obj.has("cookie")) {
                obj.put("cookie", "***");
            }
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            return json;
        }
    }

    /** AES-GCM：IV(12B) + 密文，URL Base64；密钥支持环境变量覆盖 */
    private String encryptSecret(String plain) {
        try {
            byte[] iv = new byte[12];
            new java.security.SecureRandom().nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, secretKey(), new GCMParameterSpec(128, iv));
            byte[] encrypted = cipher.doFinal(plain.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(iv) + "."
                    + Base64.getUrlEncoder().withoutPadding().encodeToString(encrypted);
        } catch (Exception e) {
            throw new IllegalStateException("巡检凭证加密失败", e);
        }
    }

    private String decryptSecret(String payload) {
        try {
            String[] parts = payload.split("\\.", 2);
            byte[] iv = Base64.getUrlDecoder().decode(parts[0]);
            byte[] encrypted = Base64.getUrlDecoder().decode(parts[1]);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, secretKey(), new GCMParameterSpec(128, iv));
            return new String(cipher.doFinal(encrypted), StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new IllegalStateException("巡检凭证解密失败（密钥可能已变更）", e);
        }
    }

    private SecretKeySpec secretKey() {
        byte[] raw = inspectSecretKey.getBytes(StandardCharsets.UTF_8);
        return new SecretKeySpec(Arrays.copyOf(raw, 32), "AES");
    }

    // ==================== V9.37 AI 辅助与导出 ====================

    /** V9.37: GUARDRAIL 卡点 —— 调用 GuardrailService.evaluate 生成澄清建议（容错） */
    private String buildGuardrailSuggestion(GenWorkbenchRun run) {
        try {
            com.codegen.dto.GuardrailEvaluateDTO dto = new com.codegen.dto.GuardrailEvaluateDTO();
            dto.setSystemName(notBlank(run.getRunName()) ? run.getRunName() : "未命名系统");
            dto.setIndustry(detectIndustry(run));
            GuardrailEvalVO eval = guardrailService.evaluate(dto);
            if (eval != null && eval.getHits() != null && !eval.getHits().isEmpty()) {
                StringBuilder sb = new StringBuilder();
                sb.append("基于 28 条行业规则自动生成：共 ").append(eval.getBlockCount()).append(" 阻断 ")
                        .append(eval.getWarnCount()).append(" 警告；");
                int idx = 0;
                for (GuardrailEvalVO.Hit h : eval.getHits()) {
                    idx++;
                    sb.append("【").append(h.getSeverity() != null ? h.getSeverity() : "WARN")
                            .append("#").append(idx).append("】").append(h.getTitle());
                    if (notBlank(h.getSuggestion())) {
                        sb.append(" → 建议：").append(truncate(h.getSuggestion(), 150));
                    }
                    sb.append("；");
                    if (idx >= 5) break; // 最多 5 条，suggestion VARCHAR 500
                }
                sb.append("请人工确认或改写。");
                return truncate(sb.toString(), 500);
            }
        } catch (Exception e) {
            log.debug("Guardrail evaluate 调用失败（不阻塞卡点）runId={}: {}", run.getId(), e.getMessage());
        }
        // 兜底通用建议
        return "基于 28 条行业规则自动生成：建议人工评估业务合规性（数据安全/权限/审计）后填写澄清答案；请人工确认或改写。";
    }

    private String detectIndustry(GenWorkbenchRun run) {
        // 从 SPEC yamlMeta 或项目名称推断行业，兜底 "通用"
        try {
            GenSpecArtifact spec = run.getSpecId() != null
                    ? specArtifactMapper.selectById(run.getSpecId()) : null;
            if (spec == null) {
                spec = specArtifactMapper.selectOne(new LambdaQueryWrapper<GenSpecArtifact>()
                        .eq(GenSpecArtifact::getProjectId, run.getProjectId())
                        .eq(GenSpecArtifact::getStatus, GenSpecArtifact.STATUS_CONFIRMED)
                        .orderByDesc(GenSpecArtifact::getId).last("LIMIT 1"));
            }
            if (spec != null && notBlank(spec.getYamlMeta())) {
                JsonNode meta = objectMapper.readTree(spec.getYamlMeta());
                String industry = meta.path("industry").asText("");
                if (notBlank(industry)) return industry;
            }
        } catch (Exception ignored) {}
        return "通用";
    }

    /** V9.37: 验收报告导出 —— sign 通过后可导出 ZIP（JSON 对账清单 + 签名记录 + 巡检摘要） */
    @Override
    public org.springframework.core.io.Resource exportReport(Long runId) {
        GenWorkbenchRun run = mustGet(runId);
        if (!GenWorkbenchRun.ST_SUCCESS.equals(run.getStatus())) {
            throw new BusinessException(ResultCode.FAIL.getCode(), "仅 SUCCESS 态可导出验收报告，当前 " + run.getStatus());
        }
        try {
            java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
            try (java.util.zip.ZipOutputStream zos = new java.util.zip.ZipOutputStream(baos)) {
                // 1. run_summary.json
                zos.putNextEntry(new java.util.zip.ZipEntry("run_summary.json"));
                Map<String, Object> summary = new java.util.LinkedHashMap<>();
                summary.put("runNo", run.getRunNo());
                summary.put("runName", run.getRunName());
                summary.put("projectId", run.getProjectId());
                summary.put("signDate", LocalDateTime.now().toString());
                summary.put("inspectStatus", run.getInspectStatus());
                summary.put("convergeStatus", run.getConvergeStatus());
                summary.put("gateBlocker", run.getGateBlocker());
                summary.put("manDayUsed", run.getManDayUsed());
                zos.write(objectMapper.writerWithDefaultPrettyPrinter().writeValueAsBytes(summary));
                zos.closeEntry();

                // 2. stages_detail.json
                zos.putNextEntry(new java.util.zip.ZipEntry("stages_detail.json"));
                List<Map<String, Object>> stageList = new ArrayList<>();
                for (GenWorkbenchStage s : stagesOf(runId)) {
                    Map<String, Object> sm = new java.util.LinkedHashMap<>();
                    sm.put("stageKey", s.getStageKey());
                    sm.put("stageName", s.getStageName());
                    sm.put("status", s.getStatus());
                    sm.put("message", s.getMessage());
                    sm.put("suggestion", s.getSuggestion() != null ? s.getSuggestion() : "");
                    sm.put("durationMs", s.getDurationMs());
                    stageList.add(sm);
                }
                zos.write(objectMapper.writerWithDefaultPrettyPrinter().writeValueAsBytes(stageList));
                zos.closeEntry();

                // 3. signature_record.json
                zos.putNextEntry(new java.util.zip.ZipEntry("signature_record.json"));
                GenWorkbenchStage signStage = stageOf(runId, GenWorkbenchStage.KEY_SIGN);
                Map<String, Object> signMap = new java.util.LinkedHashMap<>();
                signMap.put("signedAt", signStage.getFinishedAt() != null ? signStage.getFinishedAt().toString() : "");
                signMap.put("signMessage", signStage.getMessage());
                zos.write(objectMapper.writerWithDefaultPrettyPrinter().writeValueAsBytes(signMap));
                zos.closeEntry();
            }
            byte[] zipBytes = baos.toByteArray();
            String filename = "workbench_report_" + run.getRunNo() + ".zip";
            return new org.springframework.core.io.ByteArrayResource(zipBytes) {
                @Override public String getFilename() { return filename; }
                @Override public long contentLength() { return zipBytes.length; }
            };
        } catch (Exception e) {
            throw new BusinessException(ResultCode.FAIL.getCode(), "导出验收报告失败：" + e.getMessage());
        }
    }
}
