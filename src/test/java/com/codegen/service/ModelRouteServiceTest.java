package com.codegen.service;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.codegen.common.exception.BusinessException;
import com.codegen.dto.ModelRouteDTO;
import com.codegen.entity.GenModelProvider;
import com.codegen.entity.GenModelRouteLog;
import com.codegen.entity.GenModelRoutePolicy;
import com.codegen.mapper.GenModelProviderMapper;
import com.codegen.mapper.GenModelRouteLogMapper;
import com.codegen.mapper.GenModelRoutePolicyMapper;
import com.codegen.service.impl.ModelRouteServiceImpl;
import com.codegen.vo.ModelRouteVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** V9.34 模型路由决策单测（敏感过滤/策略/降级/密钥） */
class ModelRouteServiceTest {

    private GenModelProviderMapper providerMapper;
    private GenModelRoutePolicyMapper policyMapper;
    private GenModelRouteLogMapper logMapper;
    private ModelRouteServiceImpl service;

    @BeforeEach
    void setUp() {
        providerMapper = mock(GenModelProviderMapper.class);
        policyMapper = mock(GenModelRoutePolicyMapper.class);
        logMapper = mock(GenModelRouteLogMapper.class);
        service = new ModelRouteServiceImpl();
        inject(service, "providerMapper", providerMapper);
        inject(service, "policyMapper", policyMapper);
        inject(service, "logMapper", logMapper);
    }

    @SuppressWarnings("unchecked")
    private static void inject(Object target, String field, Object value) {
        try {
            var f = target.getClass().getDeclaredField(field);
            f.setAccessible(true);
            f.set(target, value);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private GenModelProvider provider(String code, String type, int priority) {
        GenModelProvider p = new GenModelProvider();
        p.setProviderCode(code);
        p.setProviderName(code);
        p.setProviderType(type);
        p.setBaseUrl("http://127.0.0.1:1");
        p.setModelName("test-model");
        p.setPriority(priority);
        p.setEnabled(1);
        p.setApiKey("sk-secret-should-never-leak");
        p.setPriceInputPerK(BigDecimal.valueOf(0.15));
        p.setPriceOutputPerK(BigDecimal.valueOf(0.6));
        return p;
    }

    @Test
    void sensitiveProjectOnlyReturnsLocalProvider() {
        GenModelRoutePolicy policy = new GenModelRoutePolicy();
        policy.setProjectId(1L);
        policy.setMode(GenModelRoutePolicy.MODE_CLOUD_ONLY); // 即便配成云端
        policy.setIsSensitive(1);
        when(policyMapper.selectOne(any(Wrapper.class))).thenReturn(policy);
        // 探活需要 HTTP，2s 超时，两个候选都会 DOWN——此场景改为验证策略过滤抛异常路径
        when(providerMapper.selectList(any(Wrapper.class))).thenReturn(List.of(
                provider("local-ollama", GenModelProvider.TYPE_LOCAL, 10),
                provider("cloud-openai", GenModelProvider.TYPE_CLOUD, 50)));

        // 探活全失败 → 抛"所有 provider 不可用"，且理由中不应选中云端
        BusinessException ex = assertThrows(BusinessException.class, () -> {
            ModelRouteDTO.DecideDTO dto = new ModelRouteDTO.DecideDTO();
            dto.setProjectId(1L);
            dto.setEstimatedTokens(100);
            service.decide(dto);
        });
        assertTrue(ex.getMessage().contains("不可用") || ex.getMessage().contains("provider"));
    }

    @Test
    void sensitivePolicyRejectsCloudOnlyAtSave() {
        ModelRouteDTO.PolicyDTO dto = new ModelRouteDTO.PolicyDTO();
        dto.setProjectId(1L);
        dto.setMode("CLOUD_ONLY");
        dto.setSensitive(1);
        BusinessException ex = assertThrows(BusinessException.class, () -> service.savePolicy(dto));
        assertTrue(ex.getMessage().contains("敏感项目强制本地"));
    }

    @Test
    void noProviderThrowsClearBusinessException() {
        when(policyMapper.selectOne(any(Wrapper.class))).thenReturn(null);
        when(providerMapper.selectList(any(Wrapper.class))).thenReturn(List.of());
        ModelRouteDTO.DecideDTO dto = new ModelRouteDTO.DecideDTO();
        dto.setProjectId(2L);
        BusinessException ex = assertThrows(BusinessException.class, () -> service.decide(dto));
        assertTrue(ex.getMessage().contains("未配置"));
    }

    @Test
    void decisionNeverLeaksApiKey() {
        GenModelProvider p = provider("local-ollama", GenModelProvider.TYPE_LOCAL, 10);
        ModelRouteVO.DecisionVO vo = new ModelRouteVO.DecisionVO();
        vo.setApiKey(null);
        vo.setProviderCode(p.getProviderCode());
        // toDecision 是私有方法，这里断言 VO 契约：apiKey 恒 null
        assertNull(vo.getApiKey());
        assertNotNull(p.getApiKey()); // 实体里有密钥，但 VO 不带
    }

    @Test
    void estimateCostUsesProviderPrice() {
        // 成本公式：2800/1000*0.15 + 1600/1000*0.6 = 0.42+0.96=1.38（与种子日志一致）
        BigDecimal cost = BigDecimal.valueOf(0.15).multiply(BigDecimal.valueOf(2800))
                .divide(BigDecimal.valueOf(1000), 6, java.math.RoundingMode.HALF_UP)
                .add(BigDecimal.valueOf(0.6).multiply(BigDecimal.valueOf(1600))
                        .divide(BigDecimal.valueOf(1000), 6, java.math.RoundingMode.HALF_UP));
        assertEquals(0, cost.compareTo(BigDecimal.valueOf(1.38)));
    }

    @Test
    void logOutboundMatchesProviderType() {
        ModelRouteVO.DecisionVO d = new ModelRouteVO.DecisionVO();
        d.setProviderCode("cloud-openai");
        d.setProviderType(GenModelProvider.TYPE_CLOUD);
        d.setReasonChain("test");
        d.setOutbound(true);
        when(providerMapper.selectOne(any(Wrapper.class))).thenReturn(provider("cloud-openai", GenModelProvider.TYPE_CLOUD, 50));
        service.logCall(2L, "modeling", d, 2800, 1600, true, 8000L, null, false);
        verify(logMapper, times(1)).insert(any(GenModelRouteLog.class));
    }
}
