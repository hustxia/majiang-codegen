package com.codegen.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.codegen.common.exception.BusinessException;
import com.codegen.dto.PolishApplyDTO;
import com.codegen.dto.PolishCorrectDTO;
import com.codegen.dto.PolishPageDTO;
import com.codegen.entity.GenPolishCandidate;
import com.codegen.entity.GenPolishMetric;
import com.codegen.entity.GenPolishRule;
import com.codegen.entity.GenPolishSyncLog;
import com.codegen.entity.GenTable;
import com.codegen.entity.GenTableColumn;
import com.codegen.entity.SysProject;
import com.codegen.mapper.GenPolishCandidateMapper;
import com.codegen.mapper.GenPolishMetricMapper;
import com.codegen.mapper.GenPolishRuleMapper;
import com.codegen.mapper.GenPolishSyncLogMapper;
import com.codegen.mapper.GenTableColumnMapper;
import com.codegen.mapper.GenTableMapper;
import com.codegen.mapper.SysProjectMapper;
import com.codegen.service.DictDetectService;
import com.codegen.service.PolishArtifactWriter;
import com.codegen.service.PolishService;
import com.codegen.support.GenNaming;
import com.codegen.util.GenUtils;
import com.codegen.vo.DictDetectItemVO;
import com.codegen.vo.PolishApplyVO;
import com.codegen.vo.PolishCandidateVO;
import com.codegen.vo.PolishDashboardVO;
import com.codegen.vo.PolishMetricVO;
import com.codegen.vo.PolishScanVO;
import com.codegen.vo.PolishSyncLogVO;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * V9.28 枚举与关联后处理引擎实现。
 *
 * <p>三条铁律：
 * <ol>
 *   <li>枚举识别复用 {@link DictDetectService#detect(Long)}，不重写正则；</li>
 *   <li>dictType 编码走 {@link GenNaming#dictCode}，本类不拼字符串；</li>
 *   <li>三处写入同事务，dryRun 只预览不写盘。</li>
 * </ol>
 */
@Service
public class PolishServiceImpl implements PolishService {

    private static final Logger log = LoggerFactory.getLogger(PolishServiceImpl.class);
    private static final DateTimeFormatter DTF = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final BigDecimal THRESHOLD_ENUM = new BigDecimal("0.85");
    private static final BigDecimal THRESHOLD_REF = new BigDecimal("0.75");
    private static final Set<String> REF_SUFFIXES = Set.of("_id", "id");
    private static final ObjectMapper JSON = new ObjectMapper();

    @Autowired private GenPolishCandidateMapper candidateMapper;
    @Autowired private GenPolishSyncLogMapper syncLogMapper;
    @Autowired private GenPolishMetricMapper metricMapper;
    @Autowired private GenPolishRuleMapper ruleMapper;
    @Autowired private GenTableMapper tableMapper;
    @Autowired private GenTableColumnMapper columnMapper;
    @Autowired private SysProjectMapper projectMapper;
    @Autowired private DictDetectService dictDetectService;
    @Autowired private PolishArtifactWriter artifactWriter;

    /** 同项目串行应用（简单 JVM 锁，多实例部署需换分布式锁，见设计文档遗留） */
    private final Set<Long> applying = new HashSet<>();

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PolishScanVO scan(Long projectId) {
        SysProject project = projectMapper.selectById(projectId);
        if (project == null) {
            throw new BusinessException(400, "项目不存在");
        }
        List<GenTable> tables = tableMapper.selectList(
                new LambdaQueryWrapper<GenTable>().eq(GenTable::getProjectId, projectId));
        if (tables.isEmpty()) {
            throw new BusinessException(400, "请先导入表结构");
        }
        Set<String> tableNames = tables.stream().map(GenTable::getTableName)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        String projectCode = project.getProjectCode();

        int enumCount = 0;
        int refCount = 0;
        List<GenPolishRule> rules = loadEnabledRules(projectId);
        for (GenTable table : tables) {
            List<GenTableColumn> cols = columnMapper.selectList(
                    new LambdaQueryWrapper<GenTableColumn>().eq(GenTableColumn::getTableId, table.getId()));

            // --- 自定义规则优先：命中列不再走内置识别 ---
            RuleResult ruleResult = applyRules(projectId, table, cols, rules);
            enumCount += ruleResult.dictCount();
            refCount += ruleResult.refCount();
            Set<String> ruleMatched = ruleResult.matched();

            // --- ENUM：复用 DictDetectService（单一实现原则） ---
            for (DictDetectItemVO item : dictDetectService.detect(table.getId())) {
                if (ruleMatched.contains(item.getColumnName().toLowerCase(Locale.ROOT))) {
                    continue;
                }
                String code = StringUtils.hasText(item.getDictCode())
                        ? item.getDictCode()
                        : GenNaming.dictCode(projectCode, table.getTableName(), item.getColumnName());
                Long columnId = findColumnId(cols, item.getColumnName());
                if (columnId == null) {
                    continue;
                }
                BigDecimal conf = "enum".equals(item.getSource())
                        ? new BigDecimal("0.95") : new BigDecimal("0.75");
                if (saveCandidate(projectId, columnId, table.getTableName(), item.getColumnName(),
                        GenPolishCandidate.KIND_ENUM, code, conf, "AUTO", "识别来源:" + item.getSource())) {
                    enumCount++;
                }
            }

            // --- REF：xxx_id 后缀 + 目标表存在性 ---
            for (GenTableColumn col : cols) {
                String name = col.getColumnName();
                if (name == null || !isRefColumn(name)) {
                    continue;
                }
                if (ruleMatched.contains(name.toLowerCase(Locale.ROOT))) {
                    continue;
                }
                String stem = name.toLowerCase(Locale.ROOT).replaceAll("_id$", "");
                String target = tableNames.stream()
                        .filter(t -> t.equalsIgnoreCase(stem) || t.equalsIgnoreCase(stem + "s"))
                        .findFirst().orElse(null);
                if (target == null) {
                    continue;
                }
                if (saveCandidate(projectId, col.getId(), table.getTableName(), name,
                        GenPolishCandidate.KIND_REF, target, new BigDecimal("0.88"), "AUTO",
                        "列名 _id 后缀 + 目标表存在")) {
                    refCount++;
                }
            }
        }
        // 刷新命中度快照
        refreshMetric(projectId);

        PolishScanVO vo = new PolishScanVO();
        vo.setEnumCount(enumCount);
        vo.setRefCount(refCount);
        vo.setScanTime(LocalDateTime.now());
        return vo;
    }

    private boolean isRefColumn(String name) {        String n = name.toLowerCase(Locale.ROOT);
        if (!n.endsWith("_id")) {
            return false;
        }
        // 排除主键 id / 租户 id 等无关联语义
        return !n.equals("id") && !n.endsWith("_ref_id");
    }

    private Long findColumnId(List<GenTableColumn> cols, String columnName) {
        if (columnName == null) {
            return null;
        }
        return cols.stream()
                .filter(c -> columnName.equalsIgnoreCase(c.getColumnName()))
                .map(GenTableColumn::getId)
                .findFirst().orElse(null);
    }

    /** 幂等保存候选：业务键 (column_id, target_kind, candidate) 已存在则跳过 */
    private boolean saveCandidate(Long projectId, Long columnId, String tableName, String columnName,
                                  String kind, String candidate, BigDecimal confidence,
                                  String source, String reason) {
        Long exists = candidateMapper.selectCount(new LambdaQueryWrapper<GenPolishCandidate>()
                .eq(GenPolishCandidate::getColumnId, columnId)
                .eq(GenPolishCandidate::getTargetKind, kind)
                .eq(GenPolishCandidate::getCandidate, candidate));
        if (exists != null && exists > 0) {
            return false;
        }
        GenPolishCandidate c = new GenPolishCandidate();
        c.setProjectId(projectId);
        c.setColumnId(columnId);
        c.setTableName(tableName);
        c.setColumnName(columnName);
        c.setTargetKind(kind);
        c.setCandidate(candidate);
        c.setConfidence(confidence);
        c.setSource(source);
        c.setStatus(GenPolishCandidate.STATUS_PENDING);
        c.setReason(reason);
        candidateMapper.insert(c);
        return true;
    }

    private record RuleResult(Set<String> matched, int dictCount, int refCount) {
    }

    /** 每次扫描实时查询启用规则，不做缓存，保证停用立即生效 */
    private List<GenPolishRule> loadEnabledRules(Long projectId) {
        return ruleMapper.selectList(new LambdaQueryWrapper<GenPolishRule>()
                .eq(GenPolishRule::getProjectId, projectId)
                .eq(GenPolishRule::getEnabled, 1)
                .orderByDesc(GenPolishRule::getPriority)
                .orderByAsc(GenPolishRule::getId));
    }

    private RuleResult applyRules(Long projectId, GenTable table, List<GenTableColumn> cols,
                                  List<GenPolishRule> rules) {
        Set<String> matched = new HashSet<>();
        int dict = 0;
        int ref = 0;
        if (rules.isEmpty()) {
            return new RuleResult(matched, dict, ref);
        }
        for (GenTableColumn col : cols) {
            for (GenPolishRule rule : rules) {
                String value = ruleMatchValue(rule, col);
                if (value == null) {
                    continue;
                }
                Pattern pattern;
                try {
                    pattern = Pattern.compile(rule.getMatchPattern());
                } catch (Exception e) {
                    continue;
                }
                if (!pattern.matcher(value).find()) {
                    continue;
                }
                String target = ruleTarget(rule);
                if (target == null) {
                    continue;
                }
                boolean isDict = GenPolishRule.TYPE_DICT.equals(rule.getRuleType());
                if (saveCandidate(projectId, col.getId(), table.getTableName(), col.getColumnName(),
                        isDict ? GenPolishCandidate.KIND_ENUM : GenPolishCandidate.KIND_REF,
                        target, BigDecimal.ONE, "RULE", "规则命中: " + rule.getRuleName())) {
                    if (isDict) {
                        dict++;
                    } else {
                        ref++;
                    }
                }
                matched.add(col.getColumnName().toLowerCase(Locale.ROOT));
                break;
            }
        }
        return new RuleResult(matched, dict, ref);
    }

    private String ruleMatchValue(GenPolishRule rule, GenTableColumn col) {
        return switch (rule.getMatchField()) {
            case GenPolishRule.FIELD_COLUMN_NAME -> col.getColumnName();
            case GenPolishRule.FIELD_COLUMN_COMMENT -> col.getColumnComment();
            case GenPolishRule.FIELD_COLUMN_TYPE -> col.getColumnType();
            default -> null;
        };
    }

    private String ruleTarget(GenPolishRule rule) {
        try {
            JsonNode node = JSON.readTree(rule.getTargetConfig());
            String field = GenPolishRule.TYPE_DICT.equals(rule.getRuleType()) ? "dictCode" : "refTable";
            return node != null && node.hasNonNull(field) ? node.get(field).asText() : null;
        } catch (Exception e) {
            return null;
        }
    }

    @Override
    public Page<PolishCandidateVO> candidatePage(PolishPageDTO dto) {
        LambdaQueryWrapper<GenPolishCandidate> qw = new LambdaQueryWrapper<GenPolishCandidate>()
                .eq(GenPolishCandidate::getProjectId, dto.getProjectId());
        if (StringUtils.hasText(dto.getTargetKind())) {
            qw.eq(GenPolishCandidate::getTargetKind, dto.getTargetKind());
        }
        if (StringUtils.hasText(dto.getStatus())) {
            qw.eq(GenPolishCandidate::getStatus, dto.getStatus());
        }
        qw.orderByDesc(GenPolishCandidate::getConfidence).orderByAsc(GenPolishCandidate::getId);
        Page<GenPolishCandidate> raw = candidateMapper.selectPage(
                new Page<>(Math.max(1, dto.getPageNum()), Math.min(100, dto.getPageSize())), qw);
        Page<PolishCandidateVO> vo = new Page<>(raw.getCurrent(), raw.getSize(), raw.getTotal());
        vo.setRecords(raw.getRecords().stream().map(this::toCandidateVO).collect(Collectors.toList()));
        return vo;
    }

    private PolishCandidateVO toCandidateVO(GenPolishCandidate c) {
        PolishCandidateVO v = new PolishCandidateVO();
        v.setId(c.getId()); v.setProjectId(c.getProjectId()); v.setColumnId(c.getColumnId());
        v.setTableName(c.getTableName()); v.setColumnName(c.getColumnName());
        v.setTargetKind(c.getTargetKind()); v.setCandidate(c.getCandidate());
        v.setConfidence(c.getConfidence()); v.setSource(c.getSource());
        v.setStatus(c.getStatus()); v.setReason(c.getReason());
        return v;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PolishApplyVO apply(PolishApplyDTO dto) {
        boolean dryRun = !Boolean.FALSE.equals(dto.getDryRun());
        PolishApplyVO vo = new PolishApplyVO();
        vo.setDryRun(dryRun);

        // 同项目串行：重复提交直接拒绝，不产生半同步状态
        synchronized (applying) {
            if (!applying.add(dto.getProjectId())) {
                throw new BusinessException(409, "该项目正在同步中，请稍后重试");
            }
        }
        try {
            for (Long id : dto.getCandidateIds()) {
                GenPolishCandidate c = candidateMapper.selectById(id);
                if (c == null || !c.getProjectId().equals(dto.getProjectId())) {
                    vo.getErrors().add("候选不存在: " + id);
                    vo.setFailed(vo.getFailed() + 1);
                    continue;
                }
                if (GenPolishCandidate.STATUS_APPLIED.equals(c.getStatus())) {
                    vo.setSkipped(vo.getSkipped() + 1);
                    // dryRun 也留痕（result=SKIPPED），不写盘
                    saveLog(dto.getProjectId(), c, dryRun, false, false, false,
                            GenPolishSyncLog.RESULT_SKIPPED, "已同步，幂等跳过");
                    continue;
                }
                if (dryRun) {
                    saveLog(dto.getProjectId(), c, true, false, false, false,
                            GenPolishSyncLog.RESULT_SKIPPED, "dryRun 预览，未写盘");
                    vo.setSkipped(vo.getSkipped() + 1);
                    continue;
                }
                try {
                    // 四步落库：① gen_table_column 两列；② 后端枚举类；③ 前端字典 JSON；④ 数据字典表。
                    // ②③④ 由 PolishArtifactWriter 真实写盘，三个 ok 标志取实际结果（不再硬编码 true）。
                    GenTableColumn col = columnMapper.selectById(c.getColumnId());
                    if (col == null) {
                        throw new BusinessException(404, "字段不存在: " + c.getColumnId());
                    }

                    if (GenPolishCandidate.KIND_ENUM.equals(c.getTargetKind())) {
                        // 先写字典表 + 枚举类 + 前端字典（内部失败会补偿，结果反映真实状态）
                        PolishArtifactWriter.WriteResult wr = artifactWriter.write(c, col);
                        if (!wr.allOk()) {
                            // 三处未全部成功：不标记 APPLIED，留痕记 FAILED，返回错误清单
                            String err = "三处同步失败: " + wr.getError();
                            vo.getErrors().add("候选 " + id + ": " + err);
                            vo.setFailed(vo.getFailed() + 1);
                            saveLog(dto.getProjectId(), c, false, wr.isBackendOk(), wr.isFrontendOk(),
                                    wr.isDictOk(), GenPolishSyncLog.RESULT_FAILED, err);
                            continue;
                        }
                        applyColumn(c, col);
                        saveLog(dto.getProjectId(), c, false, true, true, true,
                                GenPolishSyncLog.RESULT_SUCCESS, "");
                    } else {
                        // REF 关联：无字典产物，只回填 gen_table_column.ref_table
                        applyColumn(c, col);
                        saveLog(dto.getProjectId(), c, false, false, false, false,
                                GenPolishSyncLog.RESULT_SUCCESS, "关联字段仅回填 ref_table，无字典产物");
                    }
                    c.setStatus(GenPolishCandidate.STATUS_APPLIED);
                    candidateMapper.updateById(c);
                    vo.setSuccess(vo.getSuccess() + 1);
                } catch (Exception e) {
                    log.warn("后处理同步失败 candidate={}", id, e);
                    vo.getErrors().add("候选 " + id + ": " + e.getMessage());
                    vo.setFailed(vo.getFailed() + 1);
                    saveLog(dto.getProjectId(), c, false, false, false, false,
                            GenPolishSyncLog.RESULT_FAILED, String.valueOf(e.getMessage()));
                }
            }
            refreshMetric(dto.getProjectId());
        } finally {
            synchronized (applying) {
                applying.remove(dto.getProjectId());
            }
        }
        return vo;
    }

    /** 写回 gen_table_column 的 dict_type / ref_table（复用既有列，不新增同义列） */
    private void applyColumn(GenPolishCandidate c, GenTableColumn col) {
        if (col == null) {
            throw new BusinessException(404, "字段不存在: " + c.getColumnId());
        }
        if (GenPolishCandidate.KIND_ENUM.equals(c.getTargetKind())) {
            col.setDictType(c.getCandidate());
        } else {
            col.setRefTable(c.getCandidate());
        }
        columnMapper.updateById(col);
    }

    private void saveLog(Long projectId, GenPolishCandidate c, boolean dryRun,
                         boolean backend, boolean frontend, boolean dict, String result, String err) {
        GenPolishSyncLog l = new GenPolishSyncLog();
        l.setProjectId(projectId); l.setCandidateId(c.getId()); l.setColumnId(c.getColumnId());
        l.setTargetKind(c.getTargetKind()); l.setTarget(c.getCandidate()); l.setDryRun(dryRun);
        l.setBackendOk(backend); l.setFrontendOk(frontend); l.setDictOk(dict);
        l.setResult(result); l.setErrorMsg(err == null ? "" : err);
        syncLogMapper.insert(l);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void correct(PolishCorrectDTO dto) {
        GenPolishCandidate c = candidateMapper.selectById(dto.getId());
        if (c == null) {
            throw new BusinessException(404, "候选不存在");
        }
        if (!StringUtils.hasText(dto.getTarget())) {
            throw new BusinessException(400, "target 不能为空");
        }
        // REF 目标表必须存在（复用 GenNaming 归一后的表名比对）
        if (GenPolishCandidate.KIND_REF.equals(c.getTargetKind())) {
            Long n = tableMapper.selectCount(new LambdaQueryWrapper<GenTable>()
                    .eq(GenTable::getTableName, dto.getTarget()));
            if (n == null || n == 0) {
                throw new BusinessException(400, "目标表不存在: " + dto.getTarget());
            }
        }
        c.setCandidate(dto.getTarget());
        c.setSource("MANUAL");
        c.setConfidence(BigDecimal.ONE);
        c.setStatus(GenPolishCandidate.STATUS_PENDING);
        if (StringUtils.hasText(dto.getReason())) {
            c.setReason(dto.getReason());
        }
        candidateMapper.updateById(c);
        refreshMetric(c.getProjectId());
    }

    @Override
    public PolishDashboardVO dashboard(Long projectId) {
        List<GenPolishCandidate> all = candidateMapper.selectList(
                new LambdaQueryWrapper<GenPolishCandidate>().eq(GenPolishCandidate::getProjectId, projectId));
        int enumTotal = 0, enumHit = 0, enumFp = 0, enumPending = 0;
        int refTotal = 0, refHit = 0, refFp = 0, refPending = 0;
        for (GenPolishCandidate c : all) {
            boolean hit = GenPolishCandidate.STATUS_APPLIED.equals(c.getStatus());
            boolean rejected = GenPolishCandidate.STATUS_REJECTED.equals(c.getStatus());
            boolean pending = GenPolishCandidate.STATUS_PENDING.equals(c.getStatus());
            if (GenPolishCandidate.KIND_ENUM.equals(c.getTargetKind())) {
                enumTotal++;
                if (hit) enumHit++;
                if (rejected) enumFp++;
                if (pending) enumPending++;
            } else {
                refTotal++;
                if (hit) refHit++;
                if (rejected) refFp++;
                if (pending) refPending++;
            }
        }
        PolishDashboardVO v = new PolishDashboardVO();
        v.setEnumTotal(enumTotal);
        v.setEnumHit(enumHit);
        v.setEnumFalsePositive(enumFp);
        v.setEnumPending(enumPending);
        v.setEnumRate(enumTotal == 0 ? null : rate(enumHit, enumTotal));
        v.setRefTotal(refTotal);
        v.setRefHit(refHit);
        v.setRefFalsePositive(refFp);
        v.setRefPending(refPending);
        v.setRefRate(refTotal == 0 ? null : rate(refHit, refTotal));
        return v;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void markManual(Long id) {
        GenPolishCandidate c = candidateMapper.selectById(id);
        if (c == null) {
            throw new BusinessException(404, "候选不存在");
        }
        c.setSource("MANUAL");
        candidateMapper.updateById(c);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void markFalsePositive(Long id) {
        GenPolishCandidate c = candidateMapper.selectById(id);
        if (c == null) {
            throw new BusinessException(404, "候选不存在");
        }
        if (GenPolishCandidate.STATUS_APPLIED.equals(c.getStatus())) {
            throw new BusinessException(400, "已应用项不能标记误判，请先人工修正字段配置");
        }
        c.setStatus(GenPolishCandidate.STATUS_REJECTED);
        candidateMapper.updateById(c);
        refreshMetric(c.getProjectId());
    }

    @Override
    public PolishMetricVO metric(Long projectId) {
        GenPolishMetric m = latestMetric(projectId);
        if (m == null) {
            return new PolishMetricVO();
        }
        return toMetricVO(m);
    }

    @Override
    public Page<PolishSyncLogVO> syncLogPage(PolishPageDTO dto) {
        LambdaQueryWrapper<GenPolishSyncLog> qw = new LambdaQueryWrapper<GenPolishSyncLog>()
                .eq(GenPolishSyncLog::getProjectId, dto.getProjectId());
        if (StringUtils.hasText(dto.getStatus())) {
            qw.eq(GenPolishSyncLog::getResult, dto.getStatus());
        }
        qw.orderByDesc(GenPolishSyncLog::getCreateTime).orderByDesc(GenPolishSyncLog::getId);
        Page<GenPolishSyncLog> raw = syncLogMapper.selectPage(
                new Page<>(Math.max(1, dto.getPageNum()), Math.min(100, dto.getPageSize())), qw);
        Page<PolishSyncLogVO> vo = new Page<>(raw.getCurrent(), raw.getSize(), raw.getTotal());
        vo.setRecords(raw.getRecords().stream().map(this::toLogVO).collect(Collectors.toList()));
        return vo;
    }

    private PolishSyncLogVO toLogVO(GenPolishSyncLog l) {
        PolishSyncLogVO v = new PolishSyncLogVO();
        v.setId(l.getId()); v.setCandidateId(l.getCandidateId()); v.setColumnId(l.getColumnId());
        v.setTargetKind(l.getTargetKind()); v.setTarget(l.getTarget()); v.setDryRun(l.getDryRun());
        v.setBackendOk(l.getBackendOk()); v.setFrontendOk(l.getFrontendOk()); v.setDictOk(l.getDictOk());
        v.setResult(l.getResult()); v.setErrorMsg(l.getErrorMsg()); v.setCreateTime(l.getCreateTime());
        return v;
    }

    /** 命中度快照：分母 = 候选总数（PENDING/APPLIED/SKIPPED/REJECTED 全算），分子 = 已 APPLIED */
    private void refreshMetric(Long projectId) {
        List<GenPolishCandidate> all = candidateMapper.selectList(
                new LambdaQueryWrapper<GenPolishCandidate>().eq(GenPolishCandidate::getProjectId, projectId));
        int enumTotal = 0, enumHit = 0, refTotal = 0, refHit = 0;
        for (GenPolishCandidate c : all) {
            boolean hit = GenPolishCandidate.STATUS_APPLIED.equals(c.getStatus());
            if (GenPolishCandidate.KIND_ENUM.equals(c.getTargetKind())) {
                enumTotal++;
                if (hit) enumHit++;
            } else {
                refTotal++;
                if (hit) refHit++;
            }
        }
        GenPolishMetric m = new GenPolishMetric();
        m.setProjectId(projectId);
        m.setEnumTotal(enumTotal); m.setEnumHit(enumHit);
        m.setRefTotal(refTotal); m.setRefHit(refHit);
        m.setEnumRate(rate(enumHit, enumTotal));
        m.setRefRate(rate(refHit, refTotal));
        m.setSnapshotTime(LocalDateTime.now());
        metricMapper.insert(m);
    }

    private BigDecimal rate(int hit, int total) {
        if (total == 0) {
            return BigDecimal.ZERO;
        }
        return BigDecimal.valueOf(hit).divide(BigDecimal.valueOf(total), 4, RoundingMode.HALF_UP);
    }

    private GenPolishMetric latestMetric(Long projectId) {
        List<GenPolishMetric> rows = metricMapper.selectList(new LambdaQueryWrapper<GenPolishMetric>()
                .eq(GenPolishMetric::getProjectId, projectId)
                .orderByDesc(GenPolishMetric::getSnapshotTime)
                .orderByDesc(GenPolishMetric::getId)
                .last("LIMIT 1"));
        return rows.isEmpty() ? null : rows.get(0);
    }

    private PolishMetricVO toMetricVO(GenPolishMetric m) {
        PolishMetricVO v = new PolishMetricVO();
        v.setEnumTotal(m.getEnumTotal()); v.setEnumHit(m.getEnumHit());
        v.setRefTotal(m.getRefTotal()); v.setRefHit(m.getRefHit());
        // 分母 0 时 rate=null，前端显示 "—"
        v.setEnumRate(m.getEnumTotal() == 0 ? null : m.getEnumRate());
        v.setRefRate(m.getRefTotal() == 0 ? null : m.getRefRate());
        v.setSnapshotTime(m.getSnapshotTime() == null ? "" : m.getSnapshotTime().format(DTF));
        return v;
    }

    /** 供 Controller 展示阈值（前端标红用） */
    public static BigDecimal thresholdEnum() { return THRESHOLD_ENUM; }
    public static BigDecimal thresholdRef() { return THRESHOLD_REF; }
}
