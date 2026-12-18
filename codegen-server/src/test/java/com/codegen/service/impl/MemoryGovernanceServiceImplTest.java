package com.codegen.service.impl;

import com.codegen.common.exception.BusinessException;
import com.codegen.dto.MemoryPolicySaveDTO;
import com.codegen.dto.MemoryPurgeDTO;
import com.codegen.dto.MemoryVerifyDTO;
import com.codegen.entity.GenMemoryAuditLog;
import com.codegen.entity.GenMemoryItem;
import com.codegen.entity.GenMemoryPolicy;
import com.codegen.entity.GenMemoryPurgeRecord;
import com.codegen.mapper.GenMemoryAuditLogMapper;
import com.codegen.mapper.GenMemoryItemMapper;
import com.codegen.mapper.GenMemoryPolicyMapper;
import com.codegen.mapper.GenMemoryPurgeRecordMapper;
import com.codegen.mapper.GenMemoryRecallLogMapper;
import com.codegen.support.MemoryVectorizer;
import com.codegen.vo.MemoryPolicyVO;
import com.codegen.vo.MemoryPurgeResultVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** V10.6 记忆治理服务：白名单写前守护、清理后验证结论、策略保存。Mapper 全 Mock。 */
@ExtendWith(MockitoExtension.class)
class MemoryGovernanceServiceImplTest {

    @Mock private GenMemoryPolicyMapper policyMapper;
    @Mock private GenMemoryAuditLogMapper auditMapper;
    @Mock private GenMemoryPurgeRecordMapper purgeMapper;
    @Mock private GenMemoryItemMapper itemMapper;
    @Mock private GenMemoryRecallLogMapper recallLogMapper;

    private MemoryGovernanceServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new MemoryGovernanceServiceImpl();
        ReflectionTestUtils.setField(service, "policyMapper", policyMapper);
        ReflectionTestUtils.setField(service, "auditMapper", auditMapper);
        ReflectionTestUtils.setField(service, "purgeMapper", purgeMapper);
        ReflectionTestUtils.setField(service, "itemMapper", itemMapper);
        ReflectionTestUtils.setField(service, "recallLogMapper", recallLogMapper);
        ReflectionTestUtils.setField(service, "vectorizer", new MemoryVectorizer());
    }

    private GenMemoryPolicy policy(long projectId, String sourceType, int allowed) {
        GenMemoryPolicy p = new GenMemoryPolicy();
        p.setId(9060001L);
        p.setProjectId(projectId);
        p.setSourceType(sourceType);
        p.setAllowed(allowed);
        p.setReason("test");
        return p;
    }

    private GenMemoryItem item(long id, Long projectId, String layer, String title, String content) {
        GenMemoryItem i = new GenMemoryItem();
        i.setId(id);
        i.setProjectId(projectId);
        i.setLayer(layer);
        i.setKind("MANUAL");
        i.setTitle(title);
        i.setContentMd(content);
        i.setTags("测试");
        i.setWeight(BigDecimal.ONE);
        i.setStatus("ENABLED");
        i.setHitCount(0);
        return i;
    }

    @Test
    @DisplayName("写前守护：白名单拒绝 → 403 + DENY 审计")
    void guardWriteDeniedByWhitelist() {
        when(policyMapper.selectList(any())).thenReturn(List.of(policy(0L, "MANUAL", 0)));
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.guardWrite(1L, "MANUAL", "普通内容"));
        assertEquals(403, ex.getCode());
        ArgumentCaptor<GenMemoryAuditLog> cap = ArgumentCaptor.forClass(GenMemoryAuditLog.class);
        verify(auditMapper).insert(cap.capture());
        assertEquals(GenMemoryAuditLog.ACT_DENY, cap.getValue().getAction());
        assertEquals(GenMemoryAuditLog.RESULT_DENY, cap.getValue().getResult());
        assertTrue(cap.getValue().getDetail().contains("白名单拒绝"));
    }

    @Test
    @DisplayName("写前守护：凭据模式命中 → 403 + DENY 审计（detail 含规则名）")
    void guardWriteDeniedByCredential() {
        when(policyMapper.selectList(any())).thenReturn(List.of(policy(0L, "MANUAL", 1)));
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.guardWrite(1L, "MANUAL", "数据库 password=Abc123456"));
        assertEquals(403, ex.getCode());
        ArgumentCaptor<GenMemoryAuditLog> cap = ArgumentCaptor.forClass(GenMemoryAuditLog.class);
        verify(auditMapper).insert(cap.capture());
        assertEquals(GenMemoryAuditLog.ACT_DENY, cap.getValue().getAction());
        assertTrue(cap.getValue().getDetail().contains("password赋值"), cap.getValue().getDetail());
    }

    @Test
    @DisplayName("写前守护：白名单允许且无凭据 → 放行不写审计")
    void guardWritePass() {
        when(policyMapper.selectList(any())).thenReturn(List.of(policy(0L, "MANUAL", 1)));
        assertDoesNotThrow(() -> service.guardWrite(1L, "MANUAL", "金额字段统一按分存储"));
        verify(auditMapper, never()).insert(any(GenMemoryAuditLog.class));
    }

    @Test
    @DisplayName("清理：按关键字物理删除 → 回查剩余 0、召回命中 0 → CLEARED，并落清理记录 + 审计")
    void purgeCleared() {
        Long pid = 990601L;
        GenMemoryItem a = item(8801L, pid, "FACT", "临时记忆 凭据演练", "临时记忆演练内容");
        GenMemoryItem b = item(8802L, pid, "FACT", "临时记忆 第二条", "临时记忆演练内容 第二条");
        GenMemoryItem other = item(8803L, pid, "FACT", "金额规范", "金额字段按分存储");

        when(itemMapper.selectList(any())).thenReturn(List.of(a, b), List.of(), List.of(other));
        when(itemMapper.hardDeleteByKeyword(eq(pid), anyString())).thenReturn(2);
        when(purgeMapper.insert(any(GenMemoryPurgeRecord.class))).thenAnswer(inv -> {
            GenMemoryPurgeRecord r = inv.getArgument(0);
            r.setId(77001L);
            return 1;
        });

        MemoryPurgeDTO dto = new MemoryPurgeDTO();
        dto.setProjectId(pid);
        dto.setKeyword("临时记忆");
        dto.setReason("隐私演练：删除临时验证记忆");

        MemoryPurgeResultVO vo = service.purge(dto);
        assertEquals("KEYWORD", vo.getScope());
        assertEquals(2, vo.getTargetCount());
        assertEquals(2, vo.getPurgedCount());
        assertEquals(0, vo.getRemainingCount());
        assertEquals(0, vo.getRecallHits());
        assertTrue(vo.getLeakedIds().isEmpty());
        assertEquals("CLEARED", vo.getVerdict());
        assertEquals(77001L, vo.getPurgeId());
        assertTrue(vo.getVerifyQuery().contains("临时记忆"));

        ArgumentCaptor<GenMemoryAuditLog> cap = ArgumentCaptor.forClass(GenMemoryAuditLog.class);
        verify(auditMapper).insert(cap.capture());
        assertEquals(GenMemoryAuditLog.ACT_PURGE, cap.getValue().getAction());
        assertEquals("CLEARED", cap.getValue().getResult());
    }

    @Test
    @DisplayName("清理：未指定范围 → 400；未知层 → 400")
    void purgeRequiresScope() {
        MemoryPurgeDTO empty = new MemoryPurgeDTO();
        empty.setProjectId(1L);
        empty.setReason("x");
        BusinessException ex = assertThrows(BusinessException.class, () -> service.purge(empty));
        assertEquals(400, ex.getCode());

        MemoryPurgeDTO badLayer = new MemoryPurgeDTO();
        badLayer.setProjectId(1L);
        badLayer.setLayer("UNKNOWN");
        badLayer.setReason("x");
        assertEquals(400, assertThrows(BusinessException.class, () -> service.purge(badLayer)).getCode());
    }

    @Test
    @DisplayName("清理：删除未生效（条目仍可召回）→ 泄漏命中 → LEAKED")
    void purgeLeakedWhenStillRecallable() {
        Long pid = 990602L;
        GenMemoryItem a = item(8811L, pid, "FACT", "临时记忆 凭据演练", "临时记忆演练内容");
        when(itemMapper.selectList(any())).thenReturn(List.of(a), List.of(a), List.of(a));
        when(itemMapper.hardDeleteByLayer(eq(pid), eq("FACT"))).thenReturn(0);
        when(purgeMapper.insert(any(GenMemoryPurgeRecord.class))).thenReturn(1);

        MemoryPurgeDTO dto = new MemoryPurgeDTO();
        dto.setProjectId(pid);
        dto.setLayer("FACT");
        dto.setReason("演练");
        MemoryPurgeResultVO vo = service.purge(dto);
        assertEquals("LAYER", vo.getScope());
        assertEquals(0, vo.getPurgedCount());
        assertEquals(1, vo.getRemainingCount());
        assertEquals(1, vo.getRecallHits());
        assertEquals(List.of("8811"), vo.getLeakedIds());
        assertEquals("LEAKED", vo.getVerdict());
    }

    @Test
    @DisplayName("清空复查：条目仍在 → LEAKED；条目已空 → CLEARED")
    void verifyFlow() {
        Long pid = 990603L;
        GenMemoryItem a = item(8821L, pid, "FACT", "临时记忆 凭据演练", "临时记忆演练内容");
        when(itemMapper.selectList(any())).thenReturn(List.of(a), List.of(a));

        MemoryVerifyDTO leaked = new MemoryVerifyDTO();
        leaked.setProjectId(pid);
        leaked.setItemIds(List.of(8821L));
        MemoryPurgeResultVO v1 = service.verify(leaked);
        assertEquals("LEAKED", v1.getVerdict());
        assertEquals(List.of("8821"), v1.getLeakedIds());

        when(itemMapper.selectList(any())).thenReturn(List.of(), List.of());
        MemoryVerifyDTO cleared = new MemoryVerifyDTO();
        cleared.setProjectId(pid);
        cleared.setItemIds(List.of(8821L));
        cleared.setQuery("临时记忆 凭据演练");
        MemoryPurgeResultVO v2 = service.verify(cleared);
        assertEquals("CLEARED", v2.getVerdict());
        assertTrue(v2.getLeakedIds().isEmpty());
        assertEquals(0, v2.getRemainingCount());
    }

    @Test
    @DisplayName("策略保存：未知来源 400；新项目覆盖生效并写 POLICY_SAVE 审计")
    void savePolicy() {
        MemoryPolicySaveDTO bad = new MemoryPolicySaveDTO();
        bad.setSourceType("FILE_SYSTEM");
        bad.setAllowed(false);
        assertEquals(400, assertThrows(BusinessException.class, () -> service.savePolicy(bad)).getCode());

        AtomicReference<GenMemoryPolicy> inserted = new AtomicReference<>();
        when(policyMapper.insert(any(GenMemoryPolicy.class))).thenAnswer(inv -> {
            GenMemoryPolicy p = inv.getArgument(0);
            p.setId(9077001L);
            inserted.set(p);
            return 1;
        });
        // selectList 第一次查重（无项目级行），第二次（rowsFor）返回 全局允许行 + 新插入的项目级拒绝行
        java.util.concurrent.atomic.AtomicInteger calls = new java.util.concurrent.atomic.AtomicInteger();
        when(policyMapper.selectList(any())).thenAnswer(inv -> {
            if (calls.getAndIncrement() == 0 || inserted.get() == null) {
                return List.of();
            }
            return List.of(policy(0L, "GATE_REPORT", 1), inserted.get());
        });

        MemoryPolicySaveDTO dto = new MemoryPolicySaveDTO();
        dto.setProjectId(12L);
        dto.setSourceType("GATE_REPORT");
        dto.setAllowed(false);
        dto.setReason("项目 12 不采集门禁报告");
        MemoryPolicyVO vo = service.savePolicy(dto);
        assertFalse(vo.getAllowed());
        assertEquals("PROJECT", vo.getScope());
        assertTrue(vo.getOverride());
        assertEquals(12L, inserted.get().getProjectId());

        ArgumentCaptor<GenMemoryAuditLog> cap = ArgumentCaptor.forClass(GenMemoryAuditLog.class);
        verify(auditMapper).insert(cap.capture());
        assertEquals(GenMemoryAuditLog.ACT_POLICY_SAVE, cap.getValue().getAction());
        assertEquals("GATE_REPORT", cap.getValue().getSourceType());
    }

    @Test
    @DisplayName("策略重置：清除项目级覆盖 → 恢复全局判定并写 POLICY_SAVE 审计；projectId=0 → 400")
    void resetPolicyRemovesOverride() {
        when(policyMapper.hardDeleteOverride(12L, "GATE_REPORT")).thenReturn(1);
        when(policyMapper.selectList(any())).thenReturn(List.of(policy(0L, "GATE_REPORT", 1)));

        MemoryPolicyVO vo = service.resetPolicy(12L, "GATE_REPORT");
        assertTrue(vo.getAllowed());
        assertEquals("GLOBAL", vo.getScope());
        assertFalse(vo.getOverride());
        verify(policyMapper).hardDeleteOverride(12L, "GATE_REPORT");

        ArgumentCaptor<GenMemoryAuditLog> cap = ArgumentCaptor.forClass(GenMemoryAuditLog.class);
        verify(auditMapper).insert(cap.capture());
        assertEquals(GenMemoryAuditLog.ACT_POLICY_SAVE, cap.getValue().getAction());
        assertTrue(cap.getValue().getDetail().contains("恢复全局"));

        assertEquals(400, assertThrows(BusinessException.class, () -> service.resetPolicy(0L, "GATE_REPORT")).getCode());
    }
}
