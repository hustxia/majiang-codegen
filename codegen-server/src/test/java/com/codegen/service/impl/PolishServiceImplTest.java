package com.codegen.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.codegen.common.exception.BusinessException;
import com.codegen.dto.PolishApplyDTO;
import com.codegen.dto.PolishCorrectDTO;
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
import com.codegen.vo.DictDetectItemVO;
import com.codegen.vo.PolishApplyVO;
import com.codegen.vo.PolishDashboardVO;
import com.codegen.vo.PolishMetricVO;
import com.codegen.vo.PolishScanVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * V9.28 枚举与关联后处理引擎：识别复用、dryRun、幂等、分母 0。
 * 不启 Spring，Mapper 全 Mock，只验业务逻辑。
 */
@ExtendWith(MockitoExtension.class)
class PolishServiceImplTest {

    @Mock private GenPolishCandidateMapper candidateMapper;
    @Mock private GenPolishSyncLogMapper syncLogMapper;
    @Mock private GenPolishMetricMapper metricMapper;
    @Mock private GenPolishRuleMapper ruleMapper;
    @Mock private GenTableMapper tableMapper;
    @Mock private GenTableColumnMapper columnMapper;
    @Mock private SysProjectMapper projectMapper;
    @Mock private DictDetectService dictDetectService;
    @Mock private PolishArtifactWriter artifactWriter;

    private PolishServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new PolishServiceImpl();
        ReflectionTestUtils.setField(service, "candidateMapper", candidateMapper);
        ReflectionTestUtils.setField(service, "syncLogMapper", syncLogMapper);
        ReflectionTestUtils.setField(service, "metricMapper", metricMapper);
        ReflectionTestUtils.setField(service, "ruleMapper", ruleMapper);
        ReflectionTestUtils.setField(service, "tableMapper", tableMapper);
        ReflectionTestUtils.setField(service, "columnMapper", columnMapper);
        ReflectionTestUtils.setField(service, "projectMapper", projectMapper);
        ReflectionTestUtils.setField(service, "dictDetectService", dictDetectService);
        ReflectionTestUtils.setField(service, "artifactWriter", artifactWriter);
    }

    /** 构造三处都成功的写盘结果 */
    private PolishArtifactWriter.WriteResult allOkWrite() {
        PolishArtifactWriter.WriteResult wr = new PolishArtifactWriter.WriteResult();
        wr.setBackendOk(true);
        wr.setFrontendOk(true);
        wr.setDictOk(true);
        return wr;
    }

    /** 构造字典表写失败的结果 */
    private PolishArtifactWriter.WriteResult dictFailWrite() {
        PolishArtifactWriter.WriteResult wr = new PolishArtifactWriter.WriteResult();
        wr.setBackendOk(true);
        wr.setFrontendOk(true);
        wr.setDictOk(false);
        wr.setError("sys_dict_data 表不存在");
        return wr;
    }

    private GenTable table(long id, String name) {
        GenTable t = new GenTable();
        t.setId(id); t.setTableName(name);
        return t;
    }

    private GenTableColumn column(long id, String name) {
        GenTableColumn c = new GenTableColumn();
        c.setId(id); c.setColumnName(name);
        return c;
    }

    @Test
    @DisplayName("scan：枚举识别复用 DictDetectService，不重复造轮子")
    void scanReusesDictDetect() {
        SysProject p = new SysProject();
        p.setProjectCode("cm");
        when(projectMapper.selectById(1L)).thenReturn(p);
        when(tableMapper.selectList(any(LambdaQueryWrapper.class)))
                .thenReturn(List.of(table(10L, "cm_event")));
        when(columnMapper.selectList(any(LambdaQueryWrapper.class)))
                .thenReturn(List.of(column(100L, "event_type")));

        DictDetectItemVO item = new DictDetectItemVO();
        item.setDictCode("cm_cm_event_event_type");
        item.setColumnName("event_type");
        item.setSource("enum");
        when(dictDetectService.detect(10L)).thenReturn(List.of(item));
        when(candidateMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);
        lenient().when(metricMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of());

        PolishScanVO vo = service.scan(1L);
        assertEquals(1, vo.getEnumCount());
        assertEquals(0, vo.getRefCount());
        verify(dictDetectService, times(1)).detect(10L);
        verify(candidateMapper, times(1)).insert(any(GenPolishCandidate.class));
    }

    @Test
    @DisplayName("scan：已存在候选不重复插入（幂等）")
    void scanIsIdempotent() {
        SysProject p = new SysProject();
        p.setProjectCode("cm");
        when(projectMapper.selectById(1L)).thenReturn(p);
        when(tableMapper.selectList(any(LambdaQueryWrapper.class)))
                .thenReturn(List.of(table(10L, "cm_event")));
        when(columnMapper.selectList(any(LambdaQueryWrapper.class)))
                .thenReturn(List.of(column(100L, "event_type")));
        DictDetectItemVO item = new DictDetectItemVO();
        item.setDictCode("cm_cm_event_event_type");
        item.setColumnName("event_type");
        item.setSource("enum");
        when(dictDetectService.detect(10L)).thenReturn(List.of(item));
        when(candidateMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(1L);
        lenient().when(metricMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of());

        PolishScanVO vo = service.scan(1L);
        assertEquals(0, vo.getEnumCount());
        verify(candidateMapper, never()).insert(any(GenPolishCandidate.class));
    }

    @Test
    @DisplayName("scan：无表时抛业务异常")
    void scanNoTableThrows() {
        when(projectMapper.selectById(1L)).thenReturn(new SysProject());
        when(tableMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of());
        BusinessException e = assertThrows(BusinessException.class, () -> service.scan(1L));
        assertTrue(e.getMessage().contains("请先导入表结构"));
    }

    @Test
    @DisplayName("apply：dryRun 默认 true，不写 gen_table_column")
    void applyDryRunDoesNotWriteColumn() {
        GenPolishCandidate c = candidate();
        when(candidateMapper.selectById(7L)).thenReturn(c);
        lenient().when(metricMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of());

        PolishApplyDTO dto = new PolishApplyDTO();
        dto.setProjectId(1L);
        dto.setCandidateIds(List.of(7L));
        // dryRun 默认 true
        PolishApplyVO vo = service.apply(dto);

        assertTrue(vo.getDryRun());
        assertEquals(1, vo.getSkipped());
        assertEquals(0, vo.getSuccess());
        verify(columnMapper, never()).updateById(any(GenTableColumn.class));
        verify(syncLogMapper, times(1)).insert(any(GenPolishSyncLog.class));
    }

    @Test
    @DisplayName("apply：显式 dryRun=false 才写列，且已 APPLIED 时幂等跳过")
    void applyRealWriteAndIdempotentSkip() {
        GenPolishCandidate c = candidate();
        when(candidateMapper.selectById(7L)).thenReturn(c);
        when(columnMapper.selectById(100L)).thenReturn(column(100L, "event_type"));
        when(artifactWriter.write(any(GenPolishCandidate.class), any(GenTableColumn.class)))
                .thenReturn(allOkWrite());
        lenient().when(metricMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of());

        PolishApplyDTO dto = new PolishApplyDTO();
        dto.setProjectId(1L);
        dto.setCandidateIds(List.of(7L));
        dto.setDryRun(false);
        PolishApplyVO vo = service.apply(dto);
        assertEquals(1, vo.getSuccess());
        verify(columnMapper, times(1)).updateById(any(GenTableColumn.class));

        // 第二次：已 APPLIED，幂等跳过
        c.setStatus(GenPolishCandidate.STATUS_APPLIED);
        PolishApplyVO vo2 = service.apply(dto);
        assertEquals(1, vo2.getSkipped());
        assertEquals(0, vo2.getSuccess());
        verify(columnMapper, times(1)).updateById(any(GenTableColumn.class)); // 仍只有 1 次
    }

    @Test
    @DisplayName("apply：三处写盘部分失败时不标 APPLIED，留痕 FAILED，返回错误清单")
    void applyThreePlacePartialFailureMarksFailed() {
        GenPolishCandidate c = candidate();
        when(candidateMapper.selectById(7L)).thenReturn(c);
        when(columnMapper.selectById(100L)).thenReturn(column(100L, "event_type"));
        when(artifactWriter.write(any(GenPolishCandidate.class), any(GenTableColumn.class)))
                .thenReturn(dictFailWrite());
        lenient().when(metricMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of());

        PolishApplyDTO dto = new PolishApplyDTO();
        dto.setProjectId(1L);
        dto.setCandidateIds(List.of(7L));
        dto.setDryRun(false);
        PolishApplyVO vo = service.apply(dto);

        assertEquals(0, vo.getSuccess());
        assertEquals(1, vo.getFailed());
        assertTrue(vo.getErrors().get(0).contains("三处同步失败"));
        // 失败候选不得标 APPLIED，下次可重试
        assertEquals(GenPolishCandidate.STATUS_PENDING, c.getStatus());
        verify(candidateMapper, never()).updateById(any(GenPolishCandidate.class));
        // 留痕反映真实三处状态：backend/frontend 成功、dict 失败
        org.mockito.ArgumentCaptor<GenPolishSyncLog> logCap =
                org.mockito.ArgumentCaptor.forClass(GenPolishSyncLog.class);
        verify(syncLogMapper, times(1)).insert(logCap.capture());
        assertEquals(GenPolishSyncLog.RESULT_FAILED, logCap.getValue().getResult());
        assertTrue(logCap.getValue().getBackendOk());
        assertTrue(logCap.getValue().getFrontendOk());
        assertEquals(false, logCap.getValue().getDictOk());
    }

    @Test
    @DisplayName("metric：分母 0 时 rate=null（前端显示 —）")
    void metricZeroDenominatorReturnsNullRate() {
        GenPolishMetric m = new GenPolishMetric();
        m.setEnumTotal(0); m.setEnumHit(0);
        m.setRefTotal(0); m.setRefHit(0);
        m.setEnumRate(BigDecimal.ZERO); m.setRefRate(BigDecimal.ZERO);
        when(metricMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(m));

        PolishMetricVO vo = service.metric(1L);
        assertNull(vo.getEnumRate());
        assertNull(vo.getRefRate());
    }

    @Test
    @DisplayName("correct：REF 目标表不存在时拒绝")
    void correctRejectsMissingTargetTable() {
        GenPolishCandidate c = candidate();
        c.setTargetKind(GenPolishCandidate.KIND_REF);
        when(candidateMapper.selectById(7L)).thenReturn(c);
        when(tableMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);

        PolishCorrectDTO dto = new PolishCorrectDTO();
        dto.setId(7L); dto.setTarget("not_exist_table");
        BusinessException e = assertThrows(BusinessException.class, () -> service.correct(dto));
        assertTrue(e.getMessage().contains("目标表不存在"));
        verify(candidateMapper, never()).updateById(any(GenPolishCandidate.class));
    }

    @Test
    @DisplayName("correct：手动纠正后 source=MANUAL 且置信度置 1")
    void correctSetsManualSource() {
        GenPolishCandidate c = candidate();
        c.setTargetKind(GenPolishCandidate.KIND_ENUM);
        when(candidateMapper.selectById(7L)).thenReturn(c);
        lenient().when(metricMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of());

        PolishCorrectDTO dto = new PolishCorrectDTO();
        dto.setId(7L); dto.setTarget("cm_event_type_new"); dto.setReason("人工指定");
        service.correct(dto);

        assertEquals("MANUAL", c.getSource());
        assertEquals(BigDecimal.ONE, c.getConfidence());
        assertEquals("cm_event_type_new", c.getCandidate());
        verify(candidateMapper, times(1)).updateById(c);
    }

    @Test
    @DisplayName("dashboard：按类型与状态聚合，命中率与后端一致")
    void dashboardAggregatesByKindAndStatus() {
        GenPolishCandidate e1 = candidate();
        e1.setStatus(GenPolishCandidate.STATUS_APPLIED);
        GenPolishCandidate e2 = candidate();
        e2.setStatus(GenPolishCandidate.STATUS_PENDING);
        GenPolishCandidate e3 = candidate();
        e3.setStatus(GenPolishCandidate.STATUS_REJECTED);
        GenPolishCandidate r1 = candidate();
        r1.setTargetKind(GenPolishCandidate.KIND_REF);
        r1.setStatus(GenPolishCandidate.STATUS_APPLIED);
        GenPolishCandidate r2 = candidate();
        r2.setTargetKind(GenPolishCandidate.KIND_REF);
        r2.setStatus(GenPolishCandidate.STATUS_PENDING);
        when(candidateMapper.selectList(any(LambdaQueryWrapper.class)))
                .thenReturn(List.of(e1, e2, e3, r1, r2));

        PolishDashboardVO d = service.dashboard(1L);

        assertEquals(3, d.getEnumTotal());
        assertEquals(1, d.getEnumHit());
        assertEquals(1, d.getEnumPending());
        assertEquals(1, d.getEnumFalsePositive());
        assertEquals(new BigDecimal("0.3333"), d.getEnumRate());
        assertEquals(2, d.getRefTotal());
        assertEquals(1, d.getRefHit());
        assertEquals(new BigDecimal("0.5000"), d.getRefRate());
    }

    @Test
    @DisplayName("转人工：只改 source=MANUAL，保持 PENDING")
    void markManualKeepsPending() {
        GenPolishCandidate c = candidate();
        when(candidateMapper.selectById(7L)).thenReturn(c);

        service.markManual(7L);

        assertEquals("MANUAL", c.getSource());
        assertEquals(GenPolishCandidate.STATUS_PENDING, c.getStatus());
        verify(candidateMapper, times(1)).updateById(c);
    }

    @Test
    @DisplayName("误判：已应用项拒绝标记")
    void markFalsePositiveRejectsApplied() {
        GenPolishCandidate c = candidate();
        c.setStatus(GenPolishCandidate.STATUS_APPLIED);
        when(candidateMapper.selectById(7L)).thenReturn(c);

        BusinessException e = assertThrows(BusinessException.class, () -> service.markFalsePositive(7L));
        assertTrue(e.getMessage().contains("已应用"));
        verify(candidateMapper, never()).updateById(any(GenPolishCandidate.class));
    }

    @Test
    @DisplayName("误判：未应用项置 REJECTED 并重算统计")
    void markFalsePositiveSetsRejected() {
        GenPolishCandidate c = candidate();
        when(candidateMapper.selectById(7L)).thenReturn(c);
        lenient().when(candidateMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(c));

        service.markFalsePositive(7L);

        assertEquals(GenPolishCandidate.STATUS_REJECTED, c.getStatus());
        verify(candidateMapper, times(1)).updateById(c);
    }

    @Test
    @DisplayName("scan：启用规则命中列时按规则目标落库，并跳过内置识别")
    void scanAppliesEnabledRule() {
        SysProject p = new SysProject();
        p.setProjectCode("cm");
        when(projectMapper.selectById(1L)).thenReturn(p);
        when(tableMapper.selectList(any(LambdaQueryWrapper.class)))
                .thenReturn(List.of(table(10L, "cm_event")));
        GenTableColumn col = column(100L, "order_status");
        col.setColumnComment("订单状态");
        when(columnMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(col));

        GenPolishRule rule = new GenPolishRule();
        rule.setId(1L);
        rule.setProjectId(1L);
        rule.setRuleName("状态规则");
        rule.setRuleType(GenPolishRule.TYPE_DICT);
        rule.setMatchField(GenPolishRule.FIELD_COLUMN_NAME);
        rule.setMatchPattern("status$");
        rule.setTargetConfig("{\"dictCode\":\"cm_order_status\"}");
        rule.setPriority(10);
        rule.setEnabled(1);
        when(ruleMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(rule));
        when(candidateMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);
        when(dictDetectService.detect(10L)).thenReturn(List.of());
        lenient().when(metricMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of());

        PolishScanVO vo = service.scan(1L);

        assertEquals(1, vo.getEnumCount());
        org.mockito.ArgumentCaptor<GenPolishCandidate> cap =
                org.mockito.ArgumentCaptor.forClass(GenPolishCandidate.class);
        verify(candidateMapper, times(1)).insert(cap.capture());
        assertEquals("cm_order_status", cap.getValue().getCandidate());
        assertEquals(GenPolishCandidate.KIND_ENUM, cap.getValue().getTargetKind());
        assertEquals("RULE", cap.getValue().getSource());
    }

    private GenPolishCandidate candidate() {
        GenPolishCandidate c = new GenPolishCandidate();
        c.setId(7L); c.setProjectId(1L); c.setColumnId(100L);
        c.setTableName("cm_event"); c.setColumnName("event_type");
        c.setTargetKind(GenPolishCandidate.KIND_ENUM);
        c.setCandidate("cm_event_type");
        c.setConfidence(new BigDecimal("0.95"));
        c.setSource("AUTO"); c.setStatus(GenPolishCandidate.STATUS_PENDING);
        return c;
    }
}
