package com.codegen.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.codegen.common.exception.BusinessException;
import com.codegen.dto.MemoryAuditPageDTO;
import com.codegen.dto.MemoryPolicySaveDTO;
import com.codegen.dto.MemoryPurgeDTO;
import com.codegen.dto.MemoryVerifyDTO;
import com.codegen.entity.GenMemoryAuditLog;
import com.codegen.entity.GenMemoryItem;
import com.codegen.entity.GenMemoryPolicy;
import com.codegen.entity.GenMemoryPurgeRecord;
import com.codegen.entity.GenMemoryRecallLog;
import com.codegen.mapper.GenMemoryAuditLogMapper;
import com.codegen.mapper.GenMemoryItemMapper;
import com.codegen.mapper.GenMemoryPolicyMapper;
import com.codegen.mapper.GenMemoryPurgeRecordMapper;
import com.codegen.mapper.GenMemoryRecallLogMapper;
import com.codegen.service.MemoryGovernanceService;
import com.codegen.support.MemoryVectorizer;
import com.codegen.vo.MemoryAuditVO;
import com.codegen.vo.MemoryGovernanceSummaryVO;
import com.codegen.vo.MemoryPolicyVO;
import com.codegen.vo.MemoryPurgeResultVO;
import com.codegen.vo.MemoryWhitelistCheckVO;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * V10.6 可治理记忆层实现：白名单（fail-closed）/ 凭据拦截 / 物理清理 + 清空验证 / 审计。
 *
 * <p>召回公式（2-gram 余弦 × weight × layerFactor）与 {@code MemoryServiceImpl} 保持同口径，
 * 本版不改召回算法，仅用同口径做「删除后是否仍可被召回」的复查。
 */
@Service
public class MemoryGovernanceServiceImpl implements MemoryGovernanceService {

    private static final List<String> LAYERS = List.of("WORKING", "FACT", "EPISODE");
    private static final double RECALL_THRESHOLD = 0.300d;
    private static final int MAX_SCAN_POOL = 2000;

    @Autowired private GenMemoryPolicyMapper policyMapper;
    @Autowired private GenMemoryAuditLogMapper auditMapper;
    @Autowired private GenMemoryPurgeRecordMapper purgeMapper;
    @Autowired private GenMemoryItemMapper itemMapper;
    @Autowired private GenMemoryRecallLogMapper recallLogMapper;
    @Autowired private MemoryVectorizer vectorizer;
    /** 审计独立事务（REQUIRES_NEW）：业务抛异常回滚时 DENY 审计仍需落库；单测直接 new 时为 null 走直插 */
    @Autowired(required = false) private PlatformTransactionManager txManager;

    // ------------------------------------------------------------------ 白名单

    @Override
    public List<MemoryPolicyVO> policies(Long projectId) {
        long pid = projectId == null ? 0L : projectId;
        return MemoryGovernanceRules.effectivePolicies(rowsFor(pid), pid);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MemoryPolicyVO savePolicy(MemoryPolicySaveDTO dto) {
        String st = dto.getSourceType() == null ? "" : dto.getSourceType().trim();
        if (!MemoryGovernanceRules.isKnownSource(st)) {
            throw new BusinessException(400, "未知来源类型：" + st + "（仅支持 " + MemoryGovernanceRules.SOURCE_TYPES + "）");
        }
        long pid = dto.getProjectId() == null ? 0L : dto.getProjectId();
        if (pid < 0) {
            throw new BusinessException(400, "projectId 非法：" + pid);
        }
        List<GenMemoryPolicy> existing = policyMapper.selectList(new LambdaQueryWrapper<GenMemoryPolicy>()
                .eq(GenMemoryPolicy::getProjectId, pid)
                .eq(GenMemoryPolicy::getSourceType, st));
        int allowed = Boolean.TRUE.equals(dto.getAllowed()) ? 1 : 0;
        GenMemoryPolicy row = existing.isEmpty() ? null : existing.get(0);
        if (row == null) {
            row = new GenMemoryPolicy();
            row.setProjectId(pid);
            row.setSourceType(st);
            row.setAllowed(allowed);
            row.setScopeDesc(dto.getScopeDesc() == null ? "" : dto.getScopeDesc().trim());
            row.setReason(dto.getReason() == null ? "" : dto.getReason().trim());
            policyMapper.insert(row);
        } else {
            row.setAllowed(allowed);
            if (dto.getScopeDesc() != null) {
                row.setScopeDesc(dto.getScopeDesc().trim());
            }
            if (dto.getReason() != null) {
                row.setReason(dto.getReason().trim());
            }
            policyMapper.updateById(row);
        }
        audit(pid, GenMemoryAuditLog.ACT_POLICY_SAVE, "POLICY", st, st, GenMemoryAuditLog.RESULT_OK,
                "项目 " + pid + " 来源 " + st + " allowed=" + allowed + "（" + (pid == 0 ? "全局" : "项目覆盖") + "）");
        return MemoryGovernanceRules.effectivePolicy(rowsFor(pid), pid, st);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MemoryPolicyVO resetPolicy(Long projectId, String sourceType) {
        String st = sourceType == null ? "" : sourceType.trim();
        if (!MemoryGovernanceRules.isKnownSource(st)) {
            throw new BusinessException(400, "未知来源类型：" + st);
        }
        long pid = projectId == null ? 0L : projectId;
        if (pid <= 0) {
            throw new BusinessException(400, "仅支持清除项目级覆盖（projectId 必须 > 0）");
        }
        // 物理删除覆盖行：避免反复「覆盖 → 恢复」在唯一键 (project_id, source_type, deleted) 上撞 deleted=1
        int removed = policyMapper.hardDeleteOverride(pid, st);
        audit(pid, GenMemoryAuditLog.ACT_POLICY_SAVE, "POLICY", st, st, GenMemoryAuditLog.RESULT_OK,
                "项目 " + pid + " 清除来源 " + st + " 的项目级覆盖（" + removed + " 行），恢复全局判定");
        return MemoryGovernanceRules.effectivePolicy(rowsFor(pid), pid, st);
    }

    @Override
    public MemoryWhitelistCheckVO check(Long projectId, String sourceType) {
        String st = sourceType == null ? "" : sourceType.trim();
        if (!MemoryGovernanceRules.isKnownSource(st)) {
            throw new BusinessException(400, "未知来源类型：" + st);
        }
        long pid = projectId == null ? 0L : projectId;
        MemoryPolicyVO eff = MemoryGovernanceRules.effectivePolicy(rowsFor(pid), pid, st);
        MemoryWhitelistCheckVO vo = new MemoryWhitelistCheckVO();
        vo.setProjectId(pid);
        vo.setSourceType(st);
        vo.setAllowed(eff.getAllowed());
        vo.setScope(eff.getScope());
        vo.setScopeDesc(eff.getScopeDesc());
        vo.setReason(eff.getReason());
        return vo;
    }

    @Override
    public boolean isSourceAllowed(Long projectId, String sourceType) {
        if (!MemoryGovernanceRules.isKnownSource(sourceType)) {
            return false;
        }
        long pid = projectId == null ? 0L : projectId;
        MemoryPolicyVO eff = MemoryGovernanceRules.effectivePolicy(rowsFor(pid), pid, sourceType);
        return Boolean.TRUE.equals(eff.getAllowed());
    }

    @Override
    public String scanSensitive(String text) {
        return MemoryGovernanceRules.scanSensitive(text);
    }

    @Override
    public void guardWrite(Long projectId, String sourceType, String text) {
        if (!isSourceAllowed(projectId, sourceType)) {
            audit(projectId, GenMemoryAuditLog.ACT_DENY, "SOURCE", sourceType, sourceType,
                    GenMemoryAuditLog.RESULT_DENY, "写入白名单拒绝：来源 " + sourceType + " 未开放");
            throw new BusinessException(403, "写入被白名单拒绝：来源 " + sourceType + " 未开放");
        }
        String hit = MemoryGovernanceRules.scanSensitive(text);
        if (hit != null) {
            audit(projectId, GenMemoryAuditLog.ACT_DENY, "ITEM", "", sourceType,
                    GenMemoryAuditLog.RESULT_DENY, "凭据模式命中：" + hit + "，拒绝写入");
            throw new BusinessException(403, "疑似凭据（" + hit + "），拒绝写入记忆");
        }
    }

    @Override
    public void audit(Long projectId, String action, String targetType, String targetId,
                      String sourceType, String result, String detail) {
        GenMemoryAuditLog log = new GenMemoryAuditLog();
        log.setProjectId(projectId == null ? 0L : projectId);
        log.setAction(action == null ? "" : action);
        log.setTargetType(targetType == null ? "" : targetType);
        log.setTargetId(trim(targetId == null ? "" : targetId, 64));
        log.setSourceType(sourceType == null ? "" : sourceType);
        log.setResult(result == null ? GenMemoryAuditLog.RESULT_OK : result);
        log.setDetail(trim(detail == null ? "" : detail, 500));
        if (txManager == null) {
            auditMapper.insert(log);
            return;
        }
        // 独立事务：写前守护抛 403 回滚业务事务时，DENY 审计不随之回滚（可追溯性优先）
        TransactionTemplate tt = new TransactionTemplate(txManager);
        tt.setPropagationBehavior(TransactionTemplate.PROPAGATION_REQUIRES_NEW);
        tt.executeWithoutResult(status -> auditMapper.insert(log));
    }

    // ------------------------------------------------------------------ 审计

    @Override
    public Page<MemoryAuditVO> auditPage(MemoryAuditPageDTO dto) {
        Page<GenMemoryAuditLog> p = new Page<>(dto.getPageNum() == null ? 1 : dto.getPageNum(),
                dto.getPageSize() == null ? 20 : Math.min(100, dto.getPageSize()));
        LambdaQueryWrapper<GenMemoryAuditLog> q = new LambdaQueryWrapper<GenMemoryAuditLog>()
                .eq(dto.getProjectId() != null, GenMemoryAuditLog::getProjectId, dto.getProjectId())
                .eq(StringUtils.hasText(dto.getAction()), GenMemoryAuditLog::getAction, dto.getAction())
                .eq(StringUtils.hasText(dto.getResult()), GenMemoryAuditLog::getResult, dto.getResult())
                .eq(StringUtils.hasText(dto.getSourceType()), GenMemoryAuditLog::getSourceType, dto.getSourceType())
                .orderByDesc(GenMemoryAuditLog::getCreateTime)
                .orderByDesc(GenMemoryAuditLog::getId);
        Page<GenMemoryAuditLog> raw = auditMapper.selectPage(p, q);
        Page<MemoryAuditVO> vo = new Page<>(raw.getCurrent(), raw.getSize(), raw.getTotal());
        vo.setRecords(raw.getRecords().stream().map(r -> {
            MemoryAuditVO v = new MemoryAuditVO();
            BeanUtils.copyProperties(r, v);
            return v;
        }).collect(Collectors.toList()));
        return vo;
    }

    @Override
    public MemoryGovernanceSummaryVO summary(Long projectId) {
        long pid = projectId == null ? 0L : projectId;
        MemoryGovernanceSummaryVO vo = new MemoryGovernanceSummaryVO();
        List<MemoryPolicyVO> policies = MemoryGovernanceRules.effectivePolicies(rowsFor(pid), pid);
        vo.setPolicyTotal(policies.size());
        vo.setAllowedTotal((int) policies.stream().filter(p -> Boolean.TRUE.equals(p.getAllowed())).count());
        vo.setDeniedTotal(vo.getPolicyTotal() - vo.getAllowedTotal());

        vo.setAuditTotal(countAudit(projectId, null, null, null));
        vo.setDenyCount(countAudit(projectId, null, GenMemoryAuditLog.RESULT_DENY, null));
        vo.setWriteCount(countAudit(projectId, null, null, List.of(
                GenMemoryAuditLog.ACT_CAPTURE, GenMemoryAuditLog.ACT_CREATE, GenMemoryAuditLog.ACT_UPDATE,
                GenMemoryAuditLog.ACT_TOGGLE, GenMemoryAuditLog.ACT_DELETE)));
        vo.setReadCount(countAudit(projectId, GenMemoryAuditLog.ACT_RECALL, null, null));

        vo.setPurgeCount(countPurge(projectId, null));
        vo.setClearedCount(countPurge(projectId, GenMemoryPurgeRecord.VERDICT_CLEARED));
        vo.setLeakedCount(countPurge(projectId, GenMemoryPurgeRecord.VERDICT_LEAKED));
        List<GenMemoryPurgeRecord> last = purgeMapper.selectList(new LambdaQueryWrapper<GenMemoryPurgeRecord>()
                .eq(projectId != null, GenMemoryPurgeRecord::getProjectId, projectId)
                .orderByDesc(GenMemoryPurgeRecord::getCreateTime)
                .orderByDesc(GenMemoryPurgeRecord::getId)
                .last("LIMIT 1"));
        if (!last.isEmpty()) {
            LocalDateTime t = last.get(0).getCreateTime();
            vo.setLastPurgeTime(t == null ? "" : t.toString());
            vo.setLastVerdict(last.get(0).getVerdict() == null ? "" : last.get(0).getVerdict());
        }

        Long items = itemMapper.selectCount(new LambdaQueryWrapper<GenMemoryItem>()
                .eq(projectId != null, GenMemoryItem::getProjectId, projectId));
        vo.setItemTotal(items == null ? 0L : items);
        Long logs = recallLogMapper.selectCount(new LambdaQueryWrapper<GenMemoryRecallLog>()
                .eq(projectId != null, GenMemoryRecallLog::getProjectId, projectId));
        vo.setRecallLogTotal(logs == null ? 0L : logs);
        return vo;
    }

    // ----------------------------------------------------------- 清理与验证

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MemoryPurgeResultVO purge(MemoryPurgeDTO dto) {
        long t0 = System.currentTimeMillis();
        Long projectId = dto.getProjectId();
        List<Long> ids = dto.getItemIds() == null ? List.of()
                : dto.getItemIds().stream().filter(Objects::nonNull).distinct().collect(Collectors.toList());
        String layer = StringUtils.hasText(dto.getLayer()) ? dto.getLayer().trim() : null;
        String keyword = StringUtils.hasText(dto.getKeyword()) ? dto.getKeyword().trim() : null;

        String scope;
        String scopeValue;
        if (!ids.isEmpty()) {
            scope = GenMemoryPurgeRecord.SCOPE_IDS;
            scopeValue = joinIds(ids);
        } else if (layer != null) {
            if (!LAYERS.contains(layer)) {
                throw new BusinessException(400, "layer 只能是 " + LAYERS);
            }
            scope = GenMemoryPurgeRecord.SCOPE_LAYER;
            scopeValue = layer;
        } else if (keyword != null) {
            scope = GenMemoryPurgeRecord.SCOPE_KEYWORD;
            scopeValue = keyword;
        } else {
            throw new BusinessException(400, "必须指定清理范围：itemIds / layer / keyword 三选一");
        }

        // 1. 清理前取目标（严格限定本项目）
        LambdaQueryWrapper<GenMemoryItem> q = new LambdaQueryWrapper<GenMemoryItem>()
                .eq(GenMemoryItem::getProjectId, projectId);
        if (GenMemoryPurgeRecord.SCOPE_IDS.equals(scope)) {
            q.in(GenMemoryItem::getId, ids);
        } else if (GenMemoryPurgeRecord.SCOPE_LAYER.equals(scope)) {
            q.eq(GenMemoryItem::getLayer, layer);
        } else {
            q.and(w -> w.like(GenMemoryItem::getTitle, keyword)
                    .or().like(GenMemoryItem::getContentMd, keyword)
                    .or().like(GenMemoryItem::getTags, keyword));
        }
        List<GenMemoryItem> targets = itemMapper.selectList(q);
        List<Long> targetIds = targets.stream().map(GenMemoryItem::getId)
                .filter(Objects::nonNull).distinct().collect(Collectors.toList());

        // 2. 物理删除（绕过 @TableLogic，确保召回彻底不命中）
        int purged = 0;
        if (!targetIds.isEmpty()) {
            if (GenMemoryPurgeRecord.SCOPE_IDS.equals(scope)) {
                purged = itemMapper.hardDeleteByIds(projectId, targetIds);
            } else if (GenMemoryPurgeRecord.SCOPE_LAYER.equals(scope)) {
                purged = itemMapper.hardDeleteByLayer(projectId, layer);
            } else {
                purged = itemMapper.hardDeleteByKeyword(projectId, likePattern(keyword));
            }
        }

        // 3. 复查：按 ID 回查 + 同口径召回复查
        List<GenMemoryItem> remaining = targetIds.isEmpty() ? List.of()
                : itemMapper.selectList(new LambdaQueryWrapper<GenMemoryItem>()
                .eq(GenMemoryItem::getProjectId, projectId)
                .in(GenMemoryItem::getId, targetIds));
        String verifyQuery = StringUtils.hasText(dto.getVerifyQuery())
                ? dto.getVerifyQuery().trim() : defaultVerifyQuery(targets);
        List<String> leaked = recallLeaks(projectId, targetIds, verifyQuery);
        String verdict = MemoryGovernanceRules.verdict(remaining.size(), leaked);

        GenMemoryPurgeRecord rec = new GenMemoryPurgeRecord();
        rec.setProjectId(projectId);
        rec.setScope(scope);
        rec.setScopeValue(trim(scopeValue, 200));
        rec.setReason(trim(dto.getReason(), 300));
        rec.setPurgedCount(purged);
        rec.setTargetCount(targets.size());
        rec.setRemainingCount(remaining.size());
        rec.setRecallHits(leaked.size());
        rec.setLeakedIds(trim(String.join(",", leaked), 500));
        rec.setVerifyQuery(trim(verifyQuery, 500));
        rec.setVerdict(verdict);
        rec.setCostMs((int) Math.max(0, System.currentTimeMillis() - t0));
        purgeMapper.insert(rec);

        audit(projectId, GenMemoryAuditLog.ACT_PURGE, "ITEM", String.valueOf(rec.getId()), "", verdict,
                "清理 scope=" + scope + "[" + scopeValue + "] 目标 " + targets.size() + " 条，物理删除 " + purged
                        + " 条，回查剩余 " + remaining.size() + "，召回命中 " + leaked.size() + "，结论 " + verdict);

        MemoryPurgeResultVO vo = new MemoryPurgeResultVO();
        vo.setPurgeId(rec.getId());
        vo.setProjectId(projectId);
        vo.setScope(scope);
        vo.setScopeValue(scopeValue);
        vo.setReason(rec.getReason());
        vo.setTargetCount(targets.size());
        vo.setPurgedCount(purged);
        vo.setRemainingCount(remaining.size());
        vo.setRecallHits(leaked.size());
        vo.setLeakedIds(leaked);
        vo.setVerifyQuery(verifyQuery);
        vo.setVerdict(verdict);
        vo.setCostMs(rec.getCostMs());
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MemoryPurgeResultVO verify(MemoryVerifyDTO dto) {
        long t0 = System.currentTimeMillis();
        Long projectId = dto.getProjectId();
        List<Long> ids = dto.getItemIds().stream().filter(Objects::nonNull).distinct().collect(Collectors.toList());
        List<GenMemoryItem> remaining = itemMapper.selectList(new LambdaQueryWrapper<GenMemoryItem>()
                .eq(GenMemoryItem::getProjectId, projectId)
                .in(GenMemoryItem::getId, ids));
        String verifyQuery = StringUtils.hasText(dto.getQuery())
                ? dto.getQuery().trim() : defaultVerifyQuery(remaining);
        List<String> leaked = recallLeaks(projectId, ids, verifyQuery);
        String verdict = MemoryGovernanceRules.verdict(remaining.size(), leaked);

        audit(projectId, GenMemoryAuditLog.ACT_VERIFY, "ITEM", joinIds(ids), "", verdict,
                "复查 " + ids.size() + " 个条目：回查剩余 " + remaining.size() + "，召回命中 " + leaked.size()
                        + "，结论 " + verdict);

        MemoryPurgeResultVO vo = new MemoryPurgeResultVO();
        vo.setProjectId(projectId);
        vo.setScope(GenMemoryPurgeRecord.SCOPE_IDS);
        vo.setScopeValue(joinIds(ids));
        vo.setReason("清空复查");
        vo.setTargetCount(ids.size());
        vo.setPurgedCount(0);
        vo.setRemainingCount(remaining.size());
        vo.setRecallHits(leaked.size());
        vo.setLeakedIds(leaked);
        vo.setVerifyQuery(verifyQuery);
        vo.setVerdict(verdict);
        vo.setCostMs((int) Math.max(0, System.currentTimeMillis() - t0));
        return vo;
    }

    // --------------------------------------------------------------- 内部工具

    private List<GenMemoryPolicy> rowsFor(long projectId) {
        return policyMapper.selectList(new LambdaQueryWrapper<GenMemoryPolicy>()
                .and(w -> w.eq(GenMemoryPolicy::getProjectId, projectId)
                        .or().eq(GenMemoryPolicy::getProjectId, GenMemoryPolicy.GLOBAL_PROJECT)));
    }

    private long countAudit(Long projectId, String action, String result, Collection<String> actionsIn) {
        LambdaQueryWrapper<GenMemoryAuditLog> w = new LambdaQueryWrapper<GenMemoryAuditLog>()
                .eq(projectId != null, GenMemoryAuditLog::getProjectId, projectId)
                .eq(action != null, GenMemoryAuditLog::getAction, action)
                .eq(result != null, GenMemoryAuditLog::getResult, result)
                .in(actionsIn != null && !actionsIn.isEmpty(), GenMemoryAuditLog::getAction,
                        actionsIn == null ? List.of() : actionsIn);
        Long c = auditMapper.selectCount(w);
        return c == null ? 0L : c;
    }

    private long countPurge(Long projectId, String verdict) {
        Long c = purgeMapper.selectCount(new LambdaQueryWrapper<GenMemoryPurgeRecord>()
                .eq(projectId != null, GenMemoryPurgeRecord::getProjectId, projectId)
                .eq(verdict != null, GenMemoryPurgeRecord::getVerdict, verdict));
        return c == null ? 0L : c;
    }

    /** 同口径复查：被删 ID 若仍存在于 ENABLED 池且召回分数 ≥ 阈值，即视为泄漏 */
    private List<String> recallLeaks(Long projectId, List<Long> targetIds, String query) {
        List<String> leaked = new ArrayList<>();
        if (targetIds.isEmpty() || !StringUtils.hasText(query)) {
            return leaked;
        }
        Map<String, Integer> qv = vectorizer.vectorize(query);
        if (qv == null || qv.isEmpty()) {
            return leaked;
        }
        Set<Long> targets = new HashSet<>(targetIds);
        List<GenMemoryItem> pool = itemMapper.selectList(new LambdaQueryWrapper<GenMemoryItem>()
                .eq(GenMemoryItem::getProjectId, projectId)
                .eq(GenMemoryItem::getStatus, GenMemoryItem.STATUS_ENABLED)
                .orderByDesc(GenMemoryItem::getCreateTime)
                .last("LIMIT " + MAX_SCAN_POOL));
        for (GenMemoryItem it : pool) {
            if (it == null || !targets.contains(it.getId())) {
                continue;
            }
            double score = vectorizer.cosine(qv, vectorizer.vectorize(
                            it.getTitle() + " " + it.getContentMd() + " " + nz(it.getTags())))
                    * weightOf(it) * layerFactor(it);
            if (score >= RECALL_THRESHOLD) {
                leaked.add(String.valueOf(it.getId()));
            }
        }
        return leaked;
    }

    private String defaultVerifyQuery(List<GenMemoryItem> targets) {
        if (targets == null || targets.isEmpty()) {
            return "";
        }
        return targets.stream().limit(3).map(GenMemoryItem::getTitle)
                .filter(StringUtils::hasText).collect(Collectors.joining(" "));
    }

    private String likePattern(String kw) {
        String esc = kw.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        return "%" + esc + "%";
    }

    private String joinIds(List<Long> ids) {
        return ids.stream().map(String::valueOf).collect(Collectors.joining(","));
    }

    /** 与 MemoryServiceImpl.layerFactor 同口径（本版不改召回算法） */
    private double layerFactor(GenMemoryItem item) {
        if (GenMemoryItem.LAYER_FACT.equals(item.getLayer())) return 1.0d;
        if (GenMemoryItem.LAYER_EPISODE.equals(item.getLayer())) return 0.9d;
        if (GenMemoryItem.LAYER_WORKING.equals(item.getLayer())) {
            boolean expired = item.getExpireTime() != null && item.getExpireTime().isBefore(LocalDateTime.now());
            return expired ? 0.06d : 0.6d;
        }
        return 0.5d;
    }

    private double weightOf(GenMemoryItem item) {
        return item.getWeight() == null ? 1d : Math.max(0d, item.getWeight().doubleValue());
    }

    private String nz(Object v) {
        return v == null ? "" : String.valueOf(v);
    }

    private String trim(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : s.substring(0, max - 1) + "…";
    }
}
