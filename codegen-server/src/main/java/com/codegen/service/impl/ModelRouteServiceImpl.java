package com.codegen.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.codegen.common.exception.BusinessException;
import com.codegen.common.result.ResultCode;
import com.codegen.dto.ModelRouteDTO;
import com.codegen.entity.GenModelProvider;
import com.codegen.entity.GenModelRouteLog;
import com.codegen.entity.GenModelRoutePolicy;
import com.codegen.mapper.GenModelProviderMapper;
import com.codegen.mapper.GenModelRouteLogMapper;
import com.codegen.mapper.GenModelRoutePolicyMapper;
import com.codegen.service.ModelRouteService;
import com.codegen.vo.ModelRouteVO;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/** 本地模型路由决策与留痕（V7.30 M3.2 / V9.34） */
@Slf4j
@Service
public class ModelRouteServiceImpl implements ModelRouteService {

    private static final BigDecimal ONE_THOUSAND = BigDecimal.valueOf(1000);

    @Autowired private GenModelProviderMapper providerMapper;
    @Autowired private GenModelRoutePolicyMapper policyMapper;
    @Autowired private GenModelRouteLogMapper logMapper;

    private final ObjectMapper objectMapper = new ObjectMapper();

    // ---------------------------------------------------------------- CRUD

    @Override
    public Page<GenModelProvider> providerPage(ModelRouteDTO.PageDTO dto) {
        Page<GenModelProvider> page = new Page<>(dto.getPageNum() == null ? 1 : dto.getPageNum(),
                dto.getPageSize() == null ? 20 : Math.min(100, dto.getPageSize()));
        LambdaQueryWrapper<GenModelProvider> q = Wrappers.lambdaQuery(GenModelProvider.class)
                .eq(StringUtils.hasText(dto.getProviderType()), GenModelProvider::getProviderType, dto.getProviderType())
                .and(StringUtils.hasText(dto.getKeyword()), w -> w
                        .like(GenModelProvider::getProviderName, dto.getKeyword())
                        .or().like(GenModelProvider::getProviderCode, dto.getKeyword()))
                .orderByAsc(GenModelProvider::getPriority);
        return providerMapper.selectPage(page, q);
    }

    @Override
    public Long saveProvider(ModelRouteDTO.ProviderDTO dto) {
        validateProvider(dto);
        if (providerMapper.selectOne(Wrappers.lambdaQuery(GenModelProvider.class)
                .eq(GenModelProvider::getProviderCode, dto.getProviderCode())) != null) {
            throw new BusinessException(ResultCode.PARAM_ERROR.getCode(), "providerCode 已存在：" + dto.getProviderCode());
        }
        GenModelProvider p = new GenModelProvider();
        applyProvider(p, dto);
        p.setHealthStatus(GenModelProvider.HEALTH_UNKNOWN);
        providerMapper.insert(p);
        return p.getId();
    }

    @Override
    public Long updateProvider(Long id, ModelRouteDTO.ProviderDTO dto) {
        GenModelProvider p = providerMapper.selectById(id);
        if (p == null) throw new BusinessException(ResultCode.PARAM_ERROR.getCode(), "provider 不存在");
        // FieldStrategy.IGNORED 风险：先 getById 带回原值，再覆盖；apiKey 传 null 时保留原密钥
        String oldKey = p.getApiKey();
        applyProvider(p, dto);
        if (!StringUtils.hasText(dto.getApiKey())) p.setApiKey(oldKey);
        providerMapper.updateById(p);
        return p.getId();
    }

    @Override
    public void toggleProvider(Long id, boolean enabled) {
        GenModelProvider p = providerMapper.selectById(id);
        if (p == null) throw new BusinessException(ResultCode.PARAM_ERROR.getCode(), "provider 不存在");
        p.setEnabled(enabled ? 1 : 0);
        providerMapper.updateById(p);
    }

    @Override
    public ModelRouteVO.HealthVO healthCheck(Long id) {
        GenModelProvider p = providerMapper.selectById(id);
        if (p == null) throw new BusinessException(ResultCode.PARAM_ERROR.getCode(), "provider 不存在");
        return probe(p);
    }

    @Override
    public Page<GenModelRoutePolicy> policyPage(ModelRouteDTO.PageDTO dto) {
        Page<GenModelRoutePolicy> page = new Page<>(dto.getPageNum() == null ? 1 : dto.getPageNum(),
                dto.getPageSize() == null ? 20 : Math.min(100, dto.getPageSize()));
        return policyMapper.selectPage(page, Wrappers.lambdaQuery(GenModelRoutePolicy.class)
                .eq(dto.getProjectId() != null, GenModelRoutePolicy::getProjectId, dto.getProjectId())
                .orderByDesc(GenModelRoutePolicy::getCreateTime));
    }

    @Override
    public Long savePolicy(ModelRouteDTO.PolicyDTO dto) {
        if (dto.getProjectId() == null) throw new BusinessException(ResultCode.PARAM_ERROR.getCode(), "projectId 必填");
        String mode = StringUtils.hasText(dto.getMode()) ? dto.getMode().toUpperCase() : GenModelRoutePolicy.MODE_AUTO;
        if (!GenModelRoutePolicy.MODE_AUTO.equals(mode) && !GenModelRoutePolicy.MODE_LOCAL_ONLY.equals(mode)
                && !GenModelRoutePolicy.MODE_CLOUD_ONLY.equals(mode)) {
            throw new BusinessException(ResultCode.PARAM_ERROR.getCode(), "mode 只能是 AUTO/LOCAL_ONLY/CLOUD_ONLY");
        }
        boolean sensitive = Integer.valueOf(1).equals(dto.getSensitive());
        if (sensitive && GenModelRoutePolicy.MODE_CLOUD_ONLY.equals(mode)) {
            throw new BusinessException(ResultCode.PARAM_ERROR.getCode(), "敏感项目强制本地，不能配置 CLOUD_ONLY");
        }
        GenModelRoutePolicy exists = policyMapper.selectOne(Wrappers.lambdaQuery(GenModelRoutePolicy.class)
                .eq(GenModelRoutePolicy::getProjectId, dto.getProjectId()));
        GenModelRoutePolicy p = exists == null ? new GenModelRoutePolicy() : exists;
        p.setProjectId(dto.getProjectId());
        p.setMode(mode);
        p.setIsSensitive(sensitive ? 1 : 0);
        p.setPrimaryProvider(dto.getPrimaryProvider());
        p.setFallbackProvider(dto.getFallbackProvider());
        p.setDailyTokenBudget(dto.getDailyTokenBudget() == null ? 0L : dto.getDailyTokenBudget());
        p.setEnabled(dto.getEnabled() == null || dto.getEnabled() == 1 ? 1 : 0);
        if (exists == null) policyMapper.insert(p); else policyMapper.updateById(p);
        return p.getId();
    }

    @Override
    public Page<GenModelRouteLog> logPage(ModelRouteDTO.PageDTO dto) {
        Page<GenModelRouteLog> page = new Page<>(dto.getPageNum() == null ? 1 : dto.getPageNum(),
                dto.getPageSize() == null ? 20 : Math.min(100, dto.getPageSize()));
        return logMapper.selectPage(page, Wrappers.lambdaQuery(GenModelRouteLog.class)
                .eq(dto.getProjectId() != null, GenModelRouteLog::getProjectId, dto.getProjectId())
                .eq(StringUtils.hasText(dto.getSelectedProvider()), GenModelRouteLog::getSelectedProvider, dto.getSelectedProvider())
                .orderByDesc(GenModelRouteLog::getCreateTime));
    }

    // ---------------------------------------------------------------- 决策引擎

    @Override
    public ModelRouteVO.DecisionVO decide(ModelRouteDTO.DecideDTO dto) {
        Long projectId = dto.getProjectId();
        GenModelRoutePolicy policy = projectId == null ? null : policyMapper.selectOne(
                Wrappers.lambdaQuery(GenModelRoutePolicy.class)
                        .eq(GenModelRoutePolicy::getProjectId, projectId)
                        .eq(GenModelRoutePolicy::getEnabled, 1));
        boolean sensitive = policy != null && Integer.valueOf(1).equals(policy.getIsSensitive());
        String mode = policy == null || !StringUtils.hasText(policy.getMode()) ? GenModelRoutePolicy.MODE_AUTO : policy.getMode();
        boolean overridden = sensitive && GenModelRoutePolicy.MODE_CLOUD_ONLY.equals(mode);
        if (overridden) mode = GenModelRoutePolicy.MODE_LOCAL_ONLY;

        List<GenModelProvider> providers = providerMapper.selectList(Wrappers.lambdaQuery(GenModelProvider.class)
                .eq(GenModelProvider::getEnabled, 1)
                .orderByAsc(GenModelProvider::getPriority));
        if (providers.isEmpty()) {
            throw new BusinessException(ResultCode.FAIL.getCode(), "未配置可用的模型 provider，请先在路由看板新增");
        }

        StringBuilder reason = new StringBuilder();
        if (sensitive) reason.append("sensitive_filter:only LOCAL; ");
        if (overridden) reason.append("policyOverride:CLOUD_ONLY->LOCAL_ONLY; ");
        reason.append("mode:").append(mode).append("; ");

        // 策略过滤：类型限定（mode 被覆盖过，lambda 必须用 final 副本）
        final String effectiveMode = mode;
        List<GenModelProvider> candidates = providers.stream().filter(p -> {
            if (sensitive && !GenModelProvider.TYPE_LOCAL.equals(p.getProviderType())) return false;
            if (GenModelRoutePolicy.MODE_LOCAL_ONLY.equals(effectiveMode) && !GenModelProvider.TYPE_LOCAL.equals(p.getProviderType())) return false;
            if (GenModelRoutePolicy.MODE_CLOUD_ONLY.equals(effectiveMode) && !GenModelProvider.TYPE_CLOUD.equals(p.getProviderType())) return false;
            return true;
        }).collect(Collectors.toList());
        if (candidates.isEmpty()) {
            throw new BusinessException(ResultCode.FAIL.getCode(), "策略过滤后无可用 provider（敏感项目必须配置本地 provider）");
        }

        // 健康度：探活（UNHEALTHY 剔除）
        List<GenModelProvider> healthy = new ArrayList<>();
        for (GenModelProvider p : candidates) {
            ModelRouteVO.HealthVO h = probe(p);
            reason.append("health:").append(p.getProviderCode()).append("=")
                    .append(GenModelProvider.HEALTHY.equals(h.getStatus()) ? "UP" : "DOWN").append("; ");
            if (GenModelProvider.HEALTHY.equals(h.getStatus())) healthy.add(p);
        }
        if (healthy.isEmpty()) {
            throw new BusinessException(ResultCode.FAIL.getCode(), "所有模型 provider 均不可用（探活失败），请检查配置或改用手动 DDL");
        }

        // 额度：预算用尽剔除 CLOUD（敏感本地不受限）
        boolean budgetExceeded = false;
        long budget = policy == null || policy.getDailyTokenBudget() == null ? 0L : policy.getDailyTokenBudget();
        int estimated = dto.getEstimatedTokens() == null ? 0 : Math.max(0, dto.getEstimatedTokens());
        List<GenModelProvider> affordable = healthy;
        if (budget > 0) {
            long used = healthy.stream()
                    .filter(p -> GenModelProvider.TYPE_CLOUD.equals(p.getProviderType()))
                    .mapToLong(p -> tokenUsedToday(p.getProviderCode())).sum();
            if (used + estimated > budget) {
                budgetExceeded = true;
                reason.append("budget:exceeded=").append(budget).append("; ");
                affordable = healthy.stream().filter(p -> GenModelProvider.TYPE_LOCAL.equals(p.getProviderType()))
                        .collect(Collectors.toList());
                if (affordable.isEmpty()) {
                    throw new BusinessException(ResultCode.FAIL.getCode(), "日 token 预算已用尽且无本地 provider 可降级");
                }
            }
        }

        // 排序：策略主 provider 优先，其次 priority
        final String primary = policy == null ? null : policy.getPrimaryProvider();
        affordable.sort((a, b) -> {
            boolean ap = a.getProviderCode().equals(primary), bp = b.getProviderCode().equals(primary);
            if (ap != bp) return ap ? -1 : 1;
            int ai = a.getPriority() == null ? 999 : a.getPriority();
            int bi = b.getPriority() == null ? 999 : b.getPriority();
            return Integer.compare(ai, bi);
        });
        GenModelProvider selected = affordable.get(0);
        reason.append("selected:").append(selected.getProviderCode());

        ModelRouteVO.DecisionVO vo = toDecision(selected, reason.toString(), sensitive, budgetExceeded, overridden);
        vo.setFallbackFrom(null);
        return vo;
    }

    @Override
    public String execute(Long projectId, String taskType, String systemPrompt, String userContent) {
        ModelRouteDTO.DecideDTO decideDto = new ModelRouteDTO.DecideDTO();
        decideDto.setProjectId(projectId);
        decideDto.setTaskType(taskType);
        decideDto.setEstimatedTokens(estimate(systemPrompt) + estimate(userContent));
        ModelRouteVO.DecisionVO decision = decide(decideDto);
        long start = System.currentTimeMillis();

        ModelRouteVO.DecisionVO used = decision;
        String fallbackFrom = null;
        try {
            String content = chat(used, systemPrompt, userContent);
            logCall(projectId, taskType, used, estimate(systemPrompt), estimate(content), true,
                    System.currentTimeMillis() - start, null, Boolean.TRUE.equals(used.getBudgetExceeded()));
            return content;
        } catch (Exception first) {
            log.warn("主 provider {} 调用失败，尝试备选: {}", used.getProviderCode(), first.getMessage());
            fallbackFrom = used.getProviderCode();
            // 备选：同策略下排除已失败 provider 再决策一次
            ModelRouteVO.DecisionVO backup = decideAlternative(decideDto, used.getProviderCode());
            if (backup == null) {
                logCall(projectId, taskType, used, 0, 0, false,
                        System.currentTimeMillis() - start, fallbackFrom, Boolean.TRUE.equals(used.getBudgetExceeded()));
                throw new BusinessException(ResultCode.FAIL.getCode(), "所有模型 provider 调用失败，请检查配置或改用手动 DDL");
            }
            used = backup;
            used.setFallbackFrom(fallbackFrom);
            try {
                String content = chat(used, systemPrompt, userContent);
                logCall(projectId, taskType, used, estimate(systemPrompt), estimate(content), true,
                        System.currentTimeMillis() - start, fallbackFrom, Boolean.TRUE.equals(used.getBudgetExceeded()));
                return content;
            } catch (Exception second) {
                logCall(projectId, taskType, used, 0, 0, false,
                        System.currentTimeMillis() - start, fallbackFrom, Boolean.TRUE.equals(used.getBudgetExceeded()));
                throw new BusinessException(ResultCode.FAIL.getCode(), "主备 provider 均调用失败，请检查配置或改用手动 DDL");
            }
        }
    }

    /** 排除指定 provider 再决策，用于主失败切备选 */
    private ModelRouteVO.DecisionVO decideAlternative(ModelRouteDTO.DecideDTO dto, String excludeCode) {
        ModelRouteVO.DecisionVO primary;
        try {
            primary = decide(dto);
        } catch (BusinessException e) {
            return null;
        }
        if (!excludeCode.equals(primary.getProviderCode())) return primary;
        GenModelProvider except = providerMapper.selectOne(Wrappers.lambdaQuery(GenModelProvider.class)
                .eq(GenModelProvider::getProviderCode, excludeCode));
        if (except == null) return null;
        // 临时剔除：直接按同类型/优先级选下一个健康 provider
        List<GenModelProvider> rest = providerMapper.selectList(Wrappers.lambdaQuery(GenModelProvider.class)
                .eq(GenModelProvider::getEnabled, 1)
                .ne(GenModelProvider::getProviderCode, excludeCode)
                .orderByAsc(GenModelProvider::getPriority));
        for (GenModelProvider p : rest) {
            if (Boolean.TRUE.equals(primary.getSensitive()) && !GenModelProvider.TYPE_LOCAL.equals(p.getProviderType())) continue;
            if (GenModelProvider.HEALTHY.equals(probe(p).getStatus())) {
                return toDecision(p, "fallback:from " + excludeCode, Boolean.TRUE.equals(primary.getSensitive()),
                        Boolean.TRUE.equals(primary.getBudgetExceeded()), Boolean.TRUE.equals(primary.getOverridden()));
            }
        }
        return null;
    }

    @Override
    public ModelRouteVO.DashboardVO dashboard() {
        ModelRouteVO.DashboardVO vo = new ModelRouteVO.DashboardVO();
        List<GenModelRouteLog> all = logMapper.selectList(Wrappers.lambdaQuery(GenModelRouteLog.class)
                .ge(GenModelRouteLog::getCreateTime, LocalDate.now().withDayOfMonth(1).atStartOfDay()));
        vo.setCallCount((long) all.size());
        vo.setSuccessCount(all.stream().filter(l -> Integer.valueOf(1).equals(l.getSuccess())).count());
        vo.setFailCount(all.stream().filter(l -> !Integer.valueOf(1).equals(l.getSuccess())).count());
        vo.setMonthCost(all.stream().map(l -> l.getCost() == null ? BigDecimal.ZERO : l.getCost())
                .reduce(BigDecimal.ZERO, BigDecimal::add).setScale(2, RoundingMode.HALF_UP));
        long local = all.stream().filter(l -> GenModelProvider.TYPE_LOCAL.equals(l.getProviderType())).count();
        vo.setLocalRatio(all.isEmpty() ? 0 : (int) Math.round(local * 100.0 / all.size()));
        vo.setSensitiveCount(policyMapper.selectCount(Wrappers.lambdaQuery(GenModelRoutePolicy.class)
                .eq(GenModelRoutePolicy::getIsSensitive, 1)));
        return vo;
    }

    @Override
    public void logCall(Long projectId, String taskType, ModelRouteVO.DecisionVO decision,
                        Integer promptTokens, Integer completionTokens, boolean success, long latencyMs,
                        String fallbackFrom, boolean budgetExceeded) {
        GenModelRouteLog l = new GenModelRouteLog();
        l.setProjectId(projectId);
        l.setTaskType(taskType);
        l.setSelectedProvider(decision.getProviderCode());
        l.setProviderType(decision.getProviderType());
        l.setCandidates(abbrev(decision.getReasonChain(), 480));
        l.setFallbackFrom(fallbackFrom);
        int pt = promptTokens == null ? 0 : promptTokens, ct = completionTokens == null ? 0 : completionTokens;
        l.setPromptTokens(pt);
        l.setCompletionTokens(ct);
        l.setTokenEstimated(0);
        GenModelProvider p = providerMapper.selectOne(Wrappers.lambdaQuery(GenModelProvider.class)
                .eq(GenModelProvider::getProviderCode, decision.getProviderCode()));
        BigDecimal cost = BigDecimal.ZERO;
        if (p != null) {
            BigDecimal in = p.getPriceInputPerK() == null ? BigDecimal.ZERO : p.getPriceInputPerK();
            BigDecimal out = p.getPriceOutputPerK() == null ? BigDecimal.ZERO : p.getPriceOutputPerK();
            cost = in.multiply(BigDecimal.valueOf(pt)).divide(ONE_THOUSAND, 6, RoundingMode.HALF_UP)
                    .add(out.multiply(BigDecimal.valueOf(ct)).divide(ONE_THOUSAND, 6, RoundingMode.HALF_UP));
        }
        l.setCost(cost);
        l.setOutbound(Boolean.TRUE.equals(decision.getOutbound()) ? 1 : 0);
        l.setSuccess(success ? 1 : 0);
        l.setLatencyMs((int) Math.min(Integer.MAX_VALUE, latencyMs));
        l.setBudgetExceeded(budgetExceeded ? 1 : 0);
        l.setOverridden(Boolean.TRUE.equals(decision.getOverridden()) ? 1 : 0);
        logMapper.insert(l);
    }

    @Override
    public long tokenUsedToday(String providerCode) {
        List<GenModelRouteLog> today = logMapper.selectList(Wrappers.lambdaQuery(GenModelRouteLog.class)
                .eq(GenModelRouteLog::getSelectedProvider, providerCode)
                .ge(GenModelRouteLog::getCreateTime, LocalDate.now().atStartOfDay()));
        return today.stream().mapToLong(l -> (l.getPromptTokens() == null ? 0 : l.getPromptTokens())
                + (l.getCompletionTokens() == null ? 0 : l.getCompletionTokens())).sum();
    }

    // ---------------------------------------------------------------- 私有方法

    private void validateProvider(ModelRouteDTO.ProviderDTO dto) {
        if (!GenModelProvider.TYPE_LOCAL.equals(dto.getProviderType())
                && !GenModelProvider.TYPE_CLOUD.equals(dto.getProviderType())) {
            throw new BusinessException(ResultCode.PARAM_ERROR.getCode(), "providerType 只能是 LOCAL/CLOUD");
        }
        if (!StringUtils.hasText(dto.getBaseUrl())) {
            throw new BusinessException(ResultCode.PARAM_ERROR.getCode(), "baseUrl 必填");
        }
    }

    private void applyProvider(GenModelProvider p, ModelRouteDTO.ProviderDTO dto) {
        p.setProviderCode(dto.getProviderCode());
        p.setProviderName(dto.getProviderName());
        p.setProviderType(dto.getProviderType());
        p.setBaseUrl(dto.getBaseUrl());
        p.setModelName(dto.getModelName());
        if (StringUtils.hasText(dto.getApiKey())) p.setApiKey(dto.getApiKey());
        p.setTimeoutSeconds(dto.getTimeoutSeconds() == null ? 600 : dto.getTimeoutSeconds());
        p.setPriceInputPerK(dto.getPriceInputPerK() == null ? BigDecimal.ZERO : dto.getPriceInputPerK());
        p.setPriceOutputPerK(dto.getPriceOutputPerK() == null ? BigDecimal.ZERO : dto.getPriceOutputPerK());
        p.setPriority(dto.getPriority() == null ? 100 : dto.getPriority());
        p.setEnabled(dto.getEnabled() == null || dto.getEnabled() == 1 ? 1 : 0);
    }

    /** 探活：LOCAL 走 /api/tags，CLOUD 走根路径 HEAD；2s 超时 */
    ModelRouteVO.HealthVO probe(GenModelProvider p) {
        ModelRouteVO.HealthVO vo = new ModelRouteVO.HealthVO();
        vo.setProviderCode(p.getProviderCode());
        long start = System.currentTimeMillis();
        String url = p.getBaseUrl() == null ? "" : p.getBaseUrl().trim();
        if (url.endsWith("/")) url = url.substring(0, url.length() - 1);
        String probeUrl = GenModelProvider.TYPE_LOCAL.equals(p.getProviderType())
                ? url.replaceAll("/v1$", "") + "/api/tags"
                : url + "/models";
        try {
            HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();
            HttpRequest req = HttpRequest.newBuilder(URI.create(probeUrl))
                    .timeout(Duration.ofSeconds(2)).GET().build();
            HttpResponse<String> resp = client.send(req, HttpResponse.BodyHandlers.ofString());
            boolean ok = resp.statusCode() >= 200 && resp.statusCode() < 500;
            vo.setStatus(ok ? GenModelProvider.HEALTHY : GenModelProvider.UNHEALTHY);
            vo.setMessage("HTTP " + resp.statusCode());
        } catch (Exception e) {
            vo.setStatus(GenModelProvider.UNHEALTHY);
            vo.setMessage(e.getClass().getSimpleName() + ": " + abbrev(e.getMessage(), 80));
        }
        vo.setLatencyMs((int) (System.currentTimeMillis() - start));
        // 探活结果回写（不因写失败影响决策）
        try {
            p.setHealthStatus(vo.getStatus());
            p.setLastCheckTime(LocalDateTime.now());
            providerMapper.updateById(p);
        } catch (Exception e) {
            log.warn("探活结果回写失败 {}: {}", p.getProviderCode(), e.getMessage());
        }
        return vo;
    }

    /** OpenAI 兼容 chat 请求，返回 content（与 AiModelServiceImpl 同款请求骨架，不复制解析逻辑） */
    private String chat(ModelRouteVO.DecisionVO d, String systemPrompt, String userContent) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", d.getModelName());
        body.put("temperature", 0.6);
        body.put("response_format", Map.of("type", "json_object"));
        body.put("messages", List.of(
                Map.of("role", "system", "content", systemPrompt),
                Map.of("role", "user", "content", userContent)));
        String base = d.getBaseUrl() == null ? "" : d.getBaseUrl().trim();
        if (base.endsWith("/")) base = base.substring(0, base.length() - 1);
        int timeout = 600;
        GenModelProvider p = providerMapper.selectOne(Wrappers.lambdaQuery(GenModelProvider.class)
                .eq(GenModelProvider::getProviderCode, d.getProviderCode()));
        if (p != null && p.getTimeoutSeconds() != null) timeout = p.getTimeoutSeconds();
        try {
            HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
            HttpRequest req = HttpRequest.newBuilder(URI.create(base + "/chat/completions"))
                    .timeout(Duration.ofSeconds(Math.max(5, timeout)))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + (d.getApiKey() == null ? "" : d.getApiKey()))
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)))
                    .build();
            HttpResponse<String> resp = client.send(req, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() != 200) throw new IllegalStateException("HTTP " + resp.statusCode());
            return objectMapper.readTree(resp.body()).path("choices").path(0).path("message").path("content").asText("");
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException(ResultCode.FAIL.getCode(), "模型调用失败：" + e.getClass().getSimpleName());
        }
    }

    private ModelRouteVO.DecisionVO toDecision(GenModelProvider p, String reason, boolean sensitive,
                                                boolean budgetExceeded, boolean overridden) {
        ModelRouteVO.DecisionVO vo = new ModelRouteVO.DecisionVO();
        vo.setProviderCode(p.getProviderCode());
        vo.setProviderName(p.getProviderName());
        vo.setProviderType(p.getProviderType());
        vo.setBaseUrl(p.getBaseUrl());
        vo.setModelName(p.getModelName());
        vo.setApiKey(null); // 密钥永不出后端
        vo.setReasonChain(reason);
        vo.setSensitive(sensitive);
        vo.setOutbound(GenModelProvider.TYPE_CLOUD.equals(p.getProviderType()));
        vo.setBudgetExceeded(budgetExceeded);
        vo.setOverridden(overridden);
        return vo;
    }

    /** 中文按 2 字符估算 1 token，英文按 4 字符 1 token（粗略，仅用于预算与成本估算） */
    private int estimate(String text) {
        if (!StringUtils.hasText(text)) return 0;
        int cjk = 0, other = 0;
        for (char c : text.toCharArray()) {
            if (c >= 0x4e00 && c <= 0x9fa5) cjk++; else other++;
        }
        return cjk / 2 + other / 4;
    }

    private static String abbrev(String s, int max) {
        if (s == null) return "";
        return s.length() > max ? s.substring(0, max) : s;
    }
}
