package com.codegen.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.codegen.common.exception.BusinessException;
import com.codegen.dto.*;
import com.codegen.entity.*;
import com.codegen.mapper.*;
import com.codegen.service.MemoryGovernanceService;
import com.codegen.service.MemoryService;
import com.codegen.support.MemoryVectorizer;
import com.codegen.vo.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 跨会话生成记忆服务实现（V7.30 M3.1 / V9.32）。
 *
 * <p>单一实现原则：召回权重口径只在 {@link #layerFactor} 一处定义；捕获幂等键只在
 * {@link #sourceKey} 一处拼装。所有查询严格按 project_id 隔离。
 */
@Service
public class MemoryServiceImpl implements MemoryService {

    private static final int MAX_CONTENT = 4000;
    private static final int MAX_RECALL_CANDIDATES = 2000;
    private static final long MAX_RECALL_MS = 500L;
    private static final int MAX_TOP_K = 20;
    private static final BigDecimal DEFAULT_MIN_SCORE = new BigDecimal("0.300");

    @Autowired private GenMemoryItemMapper itemMapper;
    @Autowired private GenMemoryRecallLogMapper logMapper;
    @Autowired private GenSpecArtifactMapper specMapper;
    @Autowired private GenQualityReportMapper reportMapper;
    @Autowired private GenInspectSignatureMapper signatureMapper;
    @Autowired private GenInspectTaskMapper inspectTaskMapper;
    @Autowired private GenReleaseChainMapper releaseMapper;
    @Autowired private MemoryVectorizer vectorizer;

    /**
     * V10.6 治理钩子（白名单 / 凭据扫描 / 审计）。可选注入：单测直接 new 时为 null 走既有路径，
     * Spring 运行时必然注入（fail-closed 生效）。
     */
    @Autowired(required = false) private MemoryGovernanceService governance;

    // ------------------------------------------------------------------ CRUD

    @Override
    public Page<MemoryItemVO> page(MemoryPageDTO dto) {
        Page<GenMemoryItem> p = new Page<>(dto.getPageNum() == null ? 1 : dto.getPageNum(),
                dto.getPageSize() == null ? 20 : Math.min(100, dto.getPageSize()));
        LambdaQueryWrapper<GenMemoryItem> q = new LambdaQueryWrapper<GenMemoryItem>()
                .eq(dto.getProjectId() != null, GenMemoryItem::getProjectId, dto.getProjectId())
                .eq(StringUtils.hasText(dto.getLayer()), GenMemoryItem::getLayer, dto.getLayer())
                .eq(StringUtils.hasText(dto.getStatus()), GenMemoryItem::getStatus, dto.getStatus())
                .and(StringUtils.hasText(dto.getKeyword()), w -> w
                        .like(GenMemoryItem::getTitle, dto.getKeyword())
                        .or().like(GenMemoryItem::getContentMd, dto.getKeyword())
                        .or().like(GenMemoryItem::getTags, dto.getKeyword()))
                .orderByDesc(GenMemoryItem::getCreateTime);
        Page<GenMemoryItem> raw = itemMapper.selectPage(p, q);
        Page<MemoryItemVO> vo = new Page<>(raw.getCurrent(), raw.getSize(), raw.getTotal());
        vo.setRecords(raw.getRecords().stream().map(this::toVO).collect(Collectors.toList()));
        return vo;
    }

    @Override
    public MemoryOverviewVO overview(Long projectId) {
        LambdaQueryWrapper<GenMemoryItem> base = new LambdaQueryWrapper<GenMemoryItem>()
                .eq(projectId != null, GenMemoryItem::getProjectId, projectId);
        List<GenMemoryItem> all = itemMapper.selectList(base);
        MemoryOverviewVO vo = new MemoryOverviewVO();
        vo.setTotal(all.size());
        vo.setFact((int) all.stream().filter(i -> GenMemoryItem.LAYER_FACT.equals(i.getLayer())).count());
        vo.setEpisode((int) all.stream().filter(i -> GenMemoryItem.LAYER_EPISODE.equals(i.getLayer())).count());
        vo.setWorking((int) all.stream().filter(i -> GenMemoryItem.LAYER_WORKING.equals(i.getLayer())).count());
        vo.setEnabled((int) all.stream().filter(i -> GenMemoryItem.STATUS_ENABLED.equals(i.getStatus())).count());
        vo.setDisabled((int) all.stream().filter(i -> GenMemoryItem.STATUS_DISABLED.equals(i.getStatus())).count());
        LocalDateTime since = LocalDateTime.now().minusDays(7);
        List<GenMemoryItem> recent = all.stream()
                .filter(i -> i.getCreateTime() != null && i.getCreateTime().isAfter(since))
                .sorted(Comparator.comparing(GenMemoryItem::getCreateTime).reversed()).toList();
        vo.setCaptured7d(recent.size());
        vo.setLastCaptureTime(recent.isEmpty() ? "" : recent.get(0).getCreateTime().toString());
        return vo;
    }

    @Override
    public MemoryItemVO detail(Long id) {
        GenMemoryItem item = requireItem(id);
        return toVO(item);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(MemoryItemDTO dto) {
        // V10.6：手工写入同样受白名单 + 凭据扫描约束
        if (governance != null) {
            governance.guardWrite(dto.getProjectId(), "MANUAL",
                    nz(dto.getTitle()) + "\n" + nz(dto.getContentMd()) + "\n" + nz(dto.getTags()));
        }
        GenMemoryItem item = new GenMemoryItem();
        applyDto(item, dto);
        item.setSourceType(GenMemoryItem.KIND_MANUAL);
        item.setSourceId(0L);
        item.setSliceKey("manual-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12));
        item.setStatus(GenMemoryItem.STATUS_ENABLED);
        item.setHitCount(0);
        itemMapper.insert(item);
        if (governance != null) {
            governance.audit(item.getProjectId(), GenMemoryAuditLog.ACT_CREATE, "ITEM",
                    String.valueOf(item.getId()), "MANUAL", GenMemoryAuditLog.RESULT_OK,
                    "手工新增记忆：" + trim(item.getTitle(), 80));
        }
        return item.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long update(Long id, MemoryItemDTO dto) {
        GenMemoryItem item = requireItem(id);
        if (governance != null) {
            governance.guardWrite(dto.getProjectId() == null ? item.getProjectId() : dto.getProjectId(), "MANUAL",
                    nz(dto.getTitle()) + "\n" + nz(dto.getContentMd()) + "\n" + nz(dto.getTags()));
        }
        applyDto(item, dto);
        itemMapper.updateById(item);
        if (governance != null) {
            governance.audit(item.getProjectId(), GenMemoryAuditLog.ACT_UPDATE, "ITEM", String.valueOf(item.getId()),
                    "MANUAL", GenMemoryAuditLog.RESULT_OK, "修改记忆：" + trim(item.getTitle(), 80));
        }
        return item.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long toggle(Long id, MemoryToggleDTO dto) {
        GenMemoryItem item = requireItem(id);
        String status = dto.getStatus();
        if (!GenMemoryItem.STATUS_ENABLED.equals(status) && !GenMemoryItem.STATUS_DISABLED.equals(status)) {
            throw new BusinessException(400, "status 只能是 ENABLED / DISABLED");
        }
        item.setStatus(status);
        itemMapper.updateById(item);
        if (governance != null) {
            governance.audit(item.getProjectId(), GenMemoryAuditLog.ACT_TOGGLE, "ITEM", String.valueOf(item.getId()),
                    "", GenMemoryAuditLog.RESULT_OK, "启停记忆 status=" + status);
        }
        return item.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean delete(Long id) {
        GenMemoryItem item = requireItem(id);
        boolean ok = itemMapper.deleteById(id) > 0;
        if (governance != null) {
            governance.audit(item.getProjectId(), GenMemoryAuditLog.ACT_DELETE, "ITEM", String.valueOf(id),
                    "", ok ? GenMemoryAuditLog.RESULT_OK : GenMemoryAuditLog.RESULT_FAIL,
                    "软删记忆：" + trim(item.getTitle(), 80) + "（可验证清空请走 /gen/memory/governance/purge）");
        }
        return ok;
    }

    // --------------------------------------------------------------- CAPTURE

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MemoryCaptureVO capture(MemoryCaptureDTO dto) {
        Long projectId = dto.getProjectId();
        MemoryCaptureVO vo = new MemoryCaptureVO();
        // 现有键集合（含软删行，避免唯一键冲突）
        Set<String> existing = itemMapper.selectList(new LambdaQueryWrapper<GenMemoryItem>()
                        .eq(GenMemoryItem::getProjectId, projectId))
                .stream().map(this::sourceKey).collect(Collectors.toSet());

        // 1. CONSTITUTION 切片 → FACT
        if (sourceBlocked(projectId, "CONSTITUTION", vo)) {
            // V10.6 白名单拒绝：来源级跳过（已记 DENY 审计）
        } else {
        List<GenSpecArtifact> artifacts = specMapper.selectList(new LambdaQueryWrapper<GenSpecArtifact>()
                .eq(GenSpecArtifact::getProjectId, projectId)
                .eq(GenSpecArtifact::getArtifactType, GenSpecArtifact.TYPE_CONSTITUTION)
                .eq(GenSpecArtifact::getStatus, GenSpecArtifact.STATUS_CONFIRMED)
                .orderByDesc(GenSpecArtifact::getVersion));
        if (!artifacts.isEmpty()) {
            GenSpecArtifact a = artifacts.get(0);
            for (Map.Entry<String, String> slice : splitByHeading(a.getContentMd()).entrySet()) {
                if (blockedByCredential(projectId, "CONSTITUTION", slice.getKey() + "\n" + slice.getValue(), vo)) {
                    continue;
                }
                if (addIfAbsent(projectId, GenMemoryItem.LAYER_FACT, GenMemoryItem.KIND_CONSTITUTION_SLICE,
                        slice.getKey(), slice.getValue(), "CONSTITUTION", a.getId(), slice.getKey(),
                        BigDecimal.ONE, existing)) {
                    vo.setAdded(vo.getAdded() + 1);
                    vo.setConstitutionSlices(vo.getConstitutionSlices() + 1);
                } else {
                    vo.setSkipped(vo.getSkipped() + 1);
                }
            }
        }
        }

        // 2. 门禁失败报告 → EPISODE
        if (sourceBlocked(projectId, "GATE_REPORT", vo)) {
            // V10.6 白名单拒绝
        } else {
        List<GenQualityReport> reports = reportMapper.selectList(new LambdaQueryWrapper<GenQualityReport>()
                .eq(GenQualityReport::getProjectId, projectId)
                .and(w -> w.eq(GenQualityReport::getStatus, "FAIL")
                        .or().gt(GenQualityReport::getBlockerCount, 0))
                .orderByDesc(GenQualityReport::getId).last("LIMIT 20"));
        for (GenQualityReport r : reports) {
            String content = "门禁状态 " + r.getStatus() + "，BLOCKER " + nz(r.getBlockerCount())
                    + " 个，WARN " + nz(r.getWarnCount()) + " 个。" + trim(r.getMessage(), 300);
            if (blockedByCredential(projectId, "GATE_REPORT", content, vo)) {
                continue;
            }
            if (addIfAbsent(projectId, GenMemoryItem.LAYER_EPISODE, GenMemoryItem.KIND_GATE_ISSUE,
                    "门禁报告 " + r.getId(), content, "GATE_REPORT", r.getId(), "BLOCKER",
                    new BigDecimal("0.900"), existing)) {
                vo.setAdded(vo.getAdded() + 1);
                vo.setGateIssues(vo.getGateIssues() + 1);
            } else {
                vo.setSkipped(vo.getSkipped() + 1);
            }
        }
        }

        // 3. 巡检签名 → EPISODE（签名表无 project_id，经任务反查）
        if (sourceBlocked(projectId, "INSPECT_SIGN", vo)) {
            // V10.6 白名单拒绝
        } else {
        List<GenInspectSignature> signs = signatureMapper.selectList(null);
        for (GenInspectSignature s : signs) {
            GenInspectTask task = inspectTaskMapper.selectById(s.getTaskId());
            if (task == null || !projectId.equals(task.getProjectId())) continue;
            String content = "巡检任务 " + s.getTaskId() + " 验收结论 " + s.getConclusion()
                    + "，签名人 " + nz(s.getSignBy()) + "。" + trim(s.getOpinion(), 300);
            if (blockedByCredential(projectId, "INSPECT_SIGN", content, vo)) {
                continue;
            }
            if (addIfAbsent(projectId, GenMemoryItem.LAYER_EPISODE, GenMemoryItem.KIND_INSPECT_SIGN,
                    "验收签名 " + s.getTaskId(), content, "INSPECT_SIGN", s.getId(), "",
                    new BigDecimal("0.900"), existing)) {
                vo.setAdded(vo.getAdded() + 1);
                vo.setInspectSigns(vo.getInspectSigns() + 1);
            } else {
                vo.setSkipped(vo.getSkipped() + 1);
            }
        }
        }

        // 4. 发布链结论 → EPISODE
        if (sourceBlocked(projectId, "RELEASE_CHAIN", vo)) {
            // V10.6 白名单拒绝
        } else {
        List<GenReleaseChain> chains = releaseMapper.selectList(new LambdaQueryWrapper<GenReleaseChain>()
                .eq(GenReleaseChain::getProjectId, projectId)
                .in(GenReleaseChain::getStatus, List.of(GenReleaseChain.STATUS_SIGNED, GenReleaseChain.STATUS_REJECTED))
                .orderByDesc(GenReleaseChain::getId).last("LIMIT 20"));
        for (GenReleaseChain c : chains) {
            String content = "发布链 " + c.getId() + "（" + c.getChainName() + "）结论 " + c.getStatus()
                    + "。" + trim(c.getLastMsg(), 300);
            if (blockedByCredential(projectId, "RELEASE_CHAIN", content, vo)) {
                continue;
            }
            if (addIfAbsent(projectId, GenMemoryItem.LAYER_EPISODE, GenMemoryItem.KIND_RELEASE_SIGN,
                    "发布链 " + c.getId(), content, "RELEASE_CHAIN", c.getId(), "",
                    new BigDecimal("0.900"), existing)) {
                vo.setAdded(vo.getAdded() + 1);
                vo.setReleaseSigns(vo.getReleaseSigns() + 1);
            } else {
                vo.setSkipped(vo.getSkipped() + 1);
            }
        }
        }
        if (governance != null) {
            governance.audit(projectId, GenMemoryAuditLog.ACT_CAPTURE, "SOURCE", "", "",
                    GenMemoryAuditLog.RESULT_OK,
                    "自动捕获 added=" + vo.getAdded() + " skipped=" + vo.getSkipped()
                            + " blockedItems=" + vo.getBlocked() + " blockedSources=" + vo.getBlockedSources());
        }
        return vo;
    }

    // ---------------------------------------------------------------- RECALL

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MemoryRecallVO recall(MemoryRecallDTO dto) {
        long start = System.currentTimeMillis();
        int topK = dto.getTopK() == null ? 5 : Math.max(1, Math.min(MAX_TOP_K, dto.getTopK()));
        BigDecimal minScore = dto.getMinScore() == null ? DEFAULT_MIN_SCORE : dto.getMinScore();
        Set<String> layers = StringUtils.hasText(dto.getLayers())
                ? Arrays.stream(dto.getLayers().split(",")).map(String::trim).filter(s -> !s.isEmpty())
                        .collect(Collectors.toSet())
                : Set.of();

        Page<GenMemoryItem> candidates = itemMapper.selectPage(
                new Page<>(1, MAX_RECALL_CANDIDATES),
                new LambdaQueryWrapper<GenMemoryItem>()
                        .eq(GenMemoryItem::getProjectId, dto.getProjectId())
                        .eq(GenMemoryItem::getStatus, GenMemoryItem.STATUS_ENABLED)
                        .notIn(!layers.isEmpty(), GenMemoryItem::getLayer, layers)
                        .orderByDesc(GenMemoryItem::getCreateTime));
        List<GenMemoryItem> pool = candidates.getRecords();
        boolean truncated = candidates.getTotal() > MAX_RECALL_CANDIDATES;

        Map<String, Integer> qVec = vectorizer.vectorize(dto.getQuery());
        List<MemoryRecallItemVO> hits = new ArrayList<>();
        if (!qVec.isEmpty()) {
            for (GenMemoryItem item : pool) {
                double score = vectorizer.cosine(qVec, vectorizer.vectorize(
                        item.getTitle() + " " + item.getContentMd() + " " + nz(item.getTags())))
                        * weightOf(item) * layerFactor(item);
                if (score >= minScore.doubleValue()) {
                    MemoryRecallItemVO hit = new MemoryRecallItemVO();
                    hit.setId(String.valueOf(item.getId()));
                    hit.setTitle(item.getTitle());
                    hit.setLayer(item.getLayer());
                    hit.setKind(item.getKind());
                    hit.setContentMd(item.getContentMd());
                    hit.setScore(BigDecimal.valueOf(score).setScale(4, RoundingMode.HALF_UP).doubleValue());
                    hits.add(hit);
                }
            }
        }
        hits.sort(Comparator.comparingDouble(MemoryRecallItemVO::getScore).reversed());
        List<MemoryRecallItemVO> top = hits.subList(0, Math.min(topK, hits.size()));

        MemoryRecallVO vo = new MemoryRecallVO();
        vo.setItems(top);
        vo.setInjectText(buildInjectText(top));
        vo.setCostMs(Math.max(0, System.currentTimeMillis() - start));
        vo.setTruncated(truncated);

        // 命中计数回写（部分字段更新，Bean 从 DB 带来原值）
        LocalDateTime now = LocalDateTime.now();
        for (MemoryRecallItemVO h : top) {
            GenMemoryItem patch = new GenMemoryItem();
            patch.setId(Long.valueOf(h.getId()));
            patch.setHitCount(nz(itemMapper.selectById(patch.getId()).getHitCount()) + 1);
            patch.setLastHitTime(now);
            itemMapper.updateById(patch);
        }

        // 召回日志（耗时上限保护：即使超时也落日志）
        GenMemoryRecallLog log = new GenMemoryRecallLog();
        log.setProjectId(dto.getProjectId());
        log.setQueryText(trim(dto.getQuery(), 500));
        log.setLayers(dto.getLayers() == null ? "" : dto.getLayers());
        log.setTopK(topK);
        log.setMinScore(minScore);
        log.setHitCount(top.size());
        log.setTopScore(top.isEmpty() ? BigDecimal.ZERO
                : BigDecimal.valueOf(top.get(0).getScore()));
        log.setCostMs((int) Math.min(MAX_RECALL_MS, vo.getCostMs()));
        log.setHitIds(top.stream().map(MemoryRecallItemVO::getId).collect(Collectors.joining(",")));
        logMapper.insert(log);
        if (governance != null) {
            governance.audit(dto.getProjectId(), GenMemoryAuditLog.ACT_RECALL, "QUERY", "", "",
                    GenMemoryAuditLog.RESULT_OK,
                    "召回 query=" + trim(dto.getQuery(), 120) + " hits=" + top.size() + " topK=" + topK
                            + " layers=" + (dto.getLayers() == null ? "" : dto.getLayers()));
        }
        return vo;
    }

    @Override
    public Page<MemoryRecallLogVO> recallLogPage(MemoryRecallLogPageDTO dto) {
        Page<GenMemoryRecallLog> p = new Page<>(dto.getPageNum() == null ? 1 : dto.getPageNum(),
                dto.getPageSize() == null ? 20 : Math.min(100, dto.getPageSize()));
        Page<GenMemoryRecallLog> raw = logMapper.selectPage(p, new LambdaQueryWrapper<GenMemoryRecallLog>()
                .eq(dto.getProjectId() != null, GenMemoryRecallLog::getProjectId, dto.getProjectId())
                .orderByDesc(GenMemoryRecallLog::getCreateTime));
        Page<MemoryRecallLogVO> vo = new Page<>(raw.getCurrent(), raw.getSize(), raw.getTotal());
        vo.setRecords(raw.getRecords().stream().map(r -> {
            MemoryRecallLogVO v = new MemoryRecallLogVO();
            org.springframework.beans.BeanUtils.copyProperties(r, v);
            return v;
        }).collect(Collectors.toList()));
        return vo;
    }

    // --------------------------------------------------------------- HELPERS

    /** V10.6：来源级白名单判定；拒绝时记 DENY 审计并登记 blockedSources */
    private boolean sourceBlocked(Long projectId, String sourceType, MemoryCaptureVO vo) {
        if (governance == null || governance.isSourceAllowed(projectId, sourceType)) {
            return false;
        }
        vo.setBlocked(vo.getBlocked() + 1);
        vo.getBlockedSources().add(sourceType);
        governance.audit(projectId, GenMemoryAuditLog.ACT_DENY, "SOURCE", sourceType, sourceType,
                GenMemoryAuditLog.RESULT_DENY, "写入白名单拒绝：捕获跳过来源 " + sourceType);
        return true;
    }

    /** V10.6：条目级凭据扫描；命中即跳过该条并记 DENY 审计 */
    private boolean blockedByCredential(Long projectId, String sourceType, String text, MemoryCaptureVO vo) {
        if (governance == null) {
            return false;
        }
        String hit = governance.scanSensitive(text);
        if (hit == null) {
            return false;
        }
        vo.setBlocked(vo.getBlocked() + 1);
        governance.audit(projectId, GenMemoryAuditLog.ACT_DENY, "SOURCE", sourceType, sourceType,
                GenMemoryAuditLog.RESULT_DENY, "凭据模式命中：" + hit + "，捕获跳过该条");
        return true;
    }

    private GenMemoryItem requireItem(Long id) {
        GenMemoryItem item = itemMapper.selectById(id);
        if (item == null) throw new BusinessException(404, "记忆条目不存在：" + id);
        return item;
    }

    private void applyDto(GenMemoryItem item, MemoryItemDTO dto) {
        item.setProjectId(dto.getProjectId());
        item.setLayer(StringUtils.hasText(dto.getLayer()) ? dto.getLayer() : GenMemoryItem.LAYER_FACT);
        item.setKind(StringUtils.hasText(dto.getKind()) ? dto.getKind() : GenMemoryItem.KIND_MANUAL);
        item.setTitle(dto.getTitle());
        item.setContentMd(trim(dto.getContentMd(), MAX_CONTENT));
        item.setTags(dto.getTags() == null ? "" : dto.getTags());
        item.setWeight(dto.getWeight() == null ? BigDecimal.ONE : dto.getWeight());
    }

    private MemoryItemVO toVO(GenMemoryItem item) {
        MemoryItemVO vo = new MemoryItemVO();
        org.springframework.beans.BeanUtils.copyProperties(item, vo);
        vo.setExpired(GenMemoryItem.LAYER_WORKING.equals(item.getLayer())
                && item.getExpireTime() != null && item.getExpireTime().isBefore(LocalDateTime.now()));
        return vo;
    }

    private boolean addIfAbsent(Long projectId, String layer, String kind, String title, String content,
                                String sourceType, Long sourceId, String sliceKey, BigDecimal weight,
                                Set<String> existing) {
        GenMemoryItem probe = new GenMemoryItem();
        probe.setProjectId(projectId);
        probe.setSourceType(sourceType);
        probe.setSourceId(sourceId == null ? 0L : sourceId);
        probe.setSliceKey(sliceKey == null ? "" : sliceKey);
        String key = sourceKey(probe);
        if (existing.contains(key)) return false;
        GenMemoryItem item = new GenMemoryItem();
        item.setProjectId(projectId);
        item.setLayer(layer);
        item.setKind(kind);
        item.setTitle(trim(title, 200));
        item.setContentMd(trim(content, MAX_CONTENT));
        item.setTags(kindLabel(kind));
        item.setSourceType(sourceType);
        item.setSourceId(sourceId == null ? 0L : sourceId);
        item.setSliceKey(sliceKey == null ? "" : sliceKey);
        item.setWeight(weight);
        item.setStatus(GenMemoryItem.STATUS_ENABLED);
        item.setHitCount(0);
        try {
            itemMapper.insert(item);
            existing.add(key);
            return true;
        } catch (org.springframework.dao.DuplicateKeyException e) {
            // 并发捕获：唯一键兜底
            existing.add(key);
            return false;
        }
    }

    private String sourceKey(GenMemoryItem i) {
        return i.getProjectId() + "|" + nz(i.getSourceType()) + "|" + nz(i.getSourceId()) + "|" + nz(i.getSliceKey());
    }

    /** 按 Markdown 二/三级标题切片；无标题时整篇作为一个切片 */
    private Map<String, String> splitByHeading(String md) {
        Map<String, String> slices = new LinkedHashMap<>();
        if (!StringUtils.hasText(md)) return slices;
        String currentTitle = "全文";
        StringBuilder buf = new StringBuilder();
        for (String line : md.replace("\r\n", "\n").split("\n")) {
            if (line.startsWith("## ") || line.startsWith("### ")) {
                if (buf.length() > 0) slices.put(currentTitle, trim(buf.toString(), MAX_CONTENT));
                currentTitle = line.replaceFirst("^#{2,3}\\s+", "").trim();
                buf.setLength(0);
            } else {
                buf.append(line).append('\n');
            }
        }
        if (buf.length() > 0) slices.put(currentTitle, trim(buf.toString(), MAX_CONTENT));
        return slices;
    }

    private String buildInjectText(List<MemoryRecallItemVO> items) {
        if (items.isEmpty()) return "";
        StringBuilder sb = new StringBuilder("## 项目记忆\n\n");
        for (MemoryRecallItemVO i : items) {
            sb.append("### ").append(i.getTitle()).append('\n')
                    .append("- 层：").append(i.getLayer()).append("｜来源：").append(i.getKind())
                    .append("｜相关度：").append(String.format(Locale.ROOT, "%.4f", i.getScore())).append("\n\n")
                    .append(i.getContentMd()).append("\n\n");
        }
        return sb.toString().trim();
    }

    private double weightOf(GenMemoryItem item) {
        return item.getWeight() == null ? 1d : Math.max(0d, item.getWeight().doubleValue());
    }

    private double layerFactor(GenMemoryItem item) {
        if (GenMemoryItem.LAYER_FACT.equals(item.getLayer())) return 1.0d;
        if (GenMemoryItem.LAYER_EPISODE.equals(item.getLayer())) return 0.9d;
        if (GenMemoryItem.LAYER_WORKING.equals(item.getLayer())) {
            boolean expired = item.getExpireTime() != null && item.getExpireTime().isBefore(LocalDateTime.now());
            return expired ? 0.06d : 0.6d;
        }
        return 0.5d;
    }

    /** 捕获条目的标签用中文，与前端 KINDS 映射一致 */
    private String kindLabel(String kind) {
        if (kind == null) return "";
        return switch (kind) {
            case GenMemoryItem.KIND_CONSTITUTION_SLICE -> "宪法切片";
            case GenMemoryItem.KIND_GATE_ISSUE -> "门禁命中";
            case GenMemoryItem.KIND_INSPECT_SIGN -> "验收签名";
            case GenMemoryItem.KIND_RELEASE_SIGN -> "发布链";
            default -> "手工";
        };
    }

    private String nz(Object v) { return v == null ? "" : String.valueOf(v); }
    private int nz(Integer v) { return v == null ? 0 : v; }
    private String trim(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : s.substring(0, max - 1) + "…";
    }
}
