package com.codegen.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.codegen.common.exception.BusinessException;
import com.codegen.dto.ModelRouteDTO;
import com.codegen.entity.GenModelProvider;
import com.codegen.entity.GenModelRouteLog;
import com.codegen.entity.GenModelRoutePolicy;
import com.codegen.vo.ModelRouteVO;

import java.util.List;

/**
 * 本地模型路由与降本（V7.30 M3.2 / V9.34）。
 *
 * <p>只做"用哪个 provider"的决策与留痕，AI HTTP 请求仍由 AiModelServiceImpl 负责（单一实现原则）。
 */
public interface ModelRouteService {

    Page<GenModelProvider> providerPage(ModelRouteDTO.PageDTO dto);

    Long saveProvider(ModelRouteDTO.ProviderDTO dto);

    Long updateProvider(Long id, ModelRouteDTO.ProviderDTO dto);

    void toggleProvider(Long id, boolean enabled);

    ModelRouteVO.HealthVO healthCheck(Long id);

    Page<GenModelRoutePolicy> policyPage(ModelRouteDTO.PageDTO dto);

    Long savePolicy(ModelRouteDTO.PolicyDTO dto);

    Page<GenModelRouteLog> logPage(ModelRouteDTO.PageDTO dto);

    /** 核心决策：敏感强制本地 → 策略过滤 → 健康度 → 额度 → 优先级，失败切备选 */
    ModelRouteVO.DecisionVO decide(ModelRouteDTO.DecideDTO dto);

    /** 决策并执行一次调用（主失败自动切备选），失败抛 BusinessException 由现有降级路径兜底 */
    String execute(Long projectId, String taskType, String systemPrompt, String userContent);

    ModelRouteVO.DashboardVO dashboard();

    /** 记录一次调用结果（token 从 usage 取，取不到按字符估算） */
    void logCall(Long projectId, String taskType, ModelRouteVO.DecisionVO decision,
                 Integer promptTokens, Integer completionTokens, boolean success, long latencyMs,
                 String fallbackFrom, boolean budgetExceeded);

    /** 近 N 日某 provider 的 token 用量（额度门禁用） */
    long tokenUsedToday(String providerCode);
}
