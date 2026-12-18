package com.codegen.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.codegen.common.exception.BusinessException;
import com.codegen.dto.InferLogPageDTO;
import com.codegen.dto.InferPolicySaveDTO;
import com.codegen.dto.InferRouteDTO;
import com.codegen.entity.GenInferRouteLog;
import com.codegen.entity.GenInferRoutePolicy;
import com.codegen.mapper.GenInferRouteLogMapper;
import com.codegen.mapper.GenInferRoutePolicyMapper;
import com.codegen.service.InferRouteService;
import com.codegen.vo.InferRouteVO;
import com.codegen.vo.InferSummaryVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Set;

/** V10.8 云边推理路由服务实现 */
@Service
public class InferRouteServiceImpl implements InferRouteService {

    private static final Set<String> KNOWN_TASKS = Set.of("MODELING", "GENERATE", "VERIFY", "CHAT", "SENSITIVE");

    @Autowired private GenInferRoutePolicyMapper policyMapper;
    @Autowired private GenInferRouteLogMapper logMapper;

    @Override
    public List<GenInferRoutePolicy> policies() {
        return policyMapper.selectList(new LambdaQueryWrapper<GenInferRoutePolicy>()
                .orderByAsc(GenInferRoutePolicy::getId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public GenInferRoutePolicy savePolicy(InferPolicySaveDTO dto) {
        String task = dto.getTaskType() == null ? "" : dto.getTaskType().trim().toUpperCase();
        if (!KNOWN_TASKS.contains(task)) {
            throw new BusinessException(400, "未知任务类型：" + task + "，可选 " + KNOWN_TASKS);
        }
        GenInferRoutePolicy item;
        if (dto.getId() != null) {
            item = policyMapper.selectById(dto.getId());
            if (item == null) throw new BusinessException(404, "策略不存在");
        } else {
            Long exists = policyMapper.selectCount(new LambdaQueryWrapper<GenInferRoutePolicy>()
                    .eq(GenInferRoutePolicy::getTaskType, task));
            if (exists != null && exists > 0) throw new BusinessException(400, "任务类型已有策略：" + task);
            item = new GenInferRoutePolicy();
            item.setTaskType(task);
        }
        if (dto.getSensitivity() != null) item.setSensitivity(dto.getSensitivity());
        if (dto.getPreferredTier() != null) item.setPreferredTier(dto.getPreferredTier());
        if (dto.getReason() != null) item.setReason(dto.getReason());
        if (dto.getEnabled() != null) item.setEnabled(dto.getEnabled());
        if (item.getSensitivity() == null) item.setSensitivity("NORMAL");
        if (item.getPreferredTier() == null) item.setPreferredTier("AUTO");
        if (item.getEnabled() == null) item.setEnabled(1);
        if (dto.getId() != null) policyMapper.updateById(item); else policyMapper.insert(item);
        return item;
    }

    @Override
    public InferRouteVO route(InferRouteDTO dto) {
        String task = dto.getTaskType() == null ? "" : dto.getTaskType().trim().toUpperCase();
        if (!KNOWN_TASKS.contains(task)) {
            throw new BusinessException(400, "未知任务类型：" + task + "，可选 " + KNOWN_TASKS);
        }
        long t0 = System.nanoTime();
        boolean offline = Boolean.TRUE.equals(dto.getOffline());
        boolean localCapable = dto.getLocalCapable() == null || dto.getLocalCapable();
        boolean localWillFail = Boolean.TRUE.equals(dto.getLocalWillFail());
        List<GenInferRoutePolicy> policies = policies();
        InferenceRouter.Decision d = InferenceRouter.route(task, dto.getSensitivity(), policies,
                offline, localCapable, localWillFail);

        GenInferRouteLog log = new GenInferRouteLog();
        log.setTaskType(task);
        log.setSensitivity(dto.getSensitivity() == null ? "NORMAL" : dto.getSensitivity().toUpperCase());
        log.setDecision(d.decision());
        log.setModel(d.model());
        log.setReason(d.reason());
        log.setOffline(offline ? 1 : 0);
        log.setLocalCapable(localCapable ? 1 : 0);
        log.setSuccess(d.success() ? 1 : 0);
        log.setCostMs((int) ((System.nanoTime() - t0) / 1_000_000));
        logMapper.insert(log);

        InferRouteVO vo = new InferRouteVO();
        vo.setTaskType(task);
        vo.setSensitivity(log.getSensitivity());
        vo.setDecision(d.decision());
        vo.setModel(d.model());
        vo.setReason(d.reason());
        vo.setOffline(d.offline());
        vo.setFallback(d.fallback());
        vo.setSuccess(d.success());
        vo.setLogId(log.getId());
        return vo;
    }

    @Override
    public Page<GenInferRouteLog> logsPage(InferLogPageDTO dto) {
        int pageNum = dto.getPageNum() == null || dto.getPageNum() < 1 ? 1 : dto.getPageNum();
        int pageSize = dto.getPageSize() == null || dto.getPageSize() < 1 ? 10 : Math.min(dto.getPageSize(), 200);
        LambdaQueryWrapper<GenInferRouteLog> q = new LambdaQueryWrapper<>();
        if (dto.getDecision() != null && !dto.getDecision().isBlank()) q.eq(GenInferRouteLog::getDecision, dto.getDecision());
        if (dto.getTaskType() != null && !dto.getTaskType().isBlank()) q.eq(GenInferRouteLog::getTaskType, dto.getTaskType().toUpperCase());
        q.orderByDesc(GenInferRouteLog::getCreateTime);
        return logMapper.selectPage(new Page<>(pageNum, pageSize), q);
    }

    @Override
    public InferSummaryVO summary() {
        InferSummaryVO vo = new InferSummaryVO();
        List<GenInferRouteLog> logs = logMapper.selectList(null);
        vo.setDecisionTotal((long) logs.size());
        long local = 0, cloud = 0, fallback = 0, blocked = 0;
        long sensitive = 0, sensitiveLocal = 0, offlineTotal = 0, offlineOk = 0;
        for (GenInferRouteLog l : logs) {
            String d = l.getDecision();
            if (GenInferRouteLog.D_LOCAL.equals(d)) local++;
            else if (GenInferRouteLog.D_CLOUD.equals(d)) cloud++;
            else if (GenInferRouteLog.D_FALLBACK_CLOUD.equals(d)) { fallback++; cloud++; }
            else if (GenInferRouteLog.D_OFFLINE_BLOCKED.equals(d)) blocked++;
            if ("SENSITIVE".equalsIgnoreCase(l.getSensitivity())) {
                sensitive++;
                if (GenInferRouteLog.D_LOCAL.equals(d)) sensitiveLocal++;
            }
            if (l.getOffline() != null && l.getOffline() == 1) {
                offlineTotal++;
                if (l.getSuccess() != null && l.getSuccess() == 1) offlineOk++;
            }
        }
        vo.setLocalCount(local);
        vo.setCloudCount(cloud);
        vo.setFallbackCount(fallback);
        vo.setOfflineBlockedCount(blocked);
        Long pc = policyMapper.selectCount(null);
        vo.setPolicyCount(pc == null ? 0L : pc);
        if (sensitive > 0) vo.setSensitiveLocalRate(BigDecimal.valueOf(sensitiveLocal * 100.0 / sensitive).setScale(2, RoundingMode.HALF_UP).doubleValue());
        if (offlineTotal > 0) vo.setOfflineAvailableRate(BigDecimal.valueOf(offlineOk * 100.0 / offlineTotal).setScale(2, RoundingMode.HALF_UP).doubleValue());
        return vo;
    }
}
