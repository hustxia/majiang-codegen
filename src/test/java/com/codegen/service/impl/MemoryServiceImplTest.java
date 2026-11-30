package com.codegen.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.codegen.common.exception.BusinessException;
import com.codegen.dto.MemoryCaptureDTO;
import com.codegen.dto.MemoryItemDTO;
import com.codegen.dto.MemoryRecallDTO;
import com.codegen.dto.MemoryToggleDTO;
import com.codegen.entity.*;
import com.codegen.mapper.*;
import com.codegen.support.MemoryVectorizer;
import com.codegen.vo.MemoryRecallVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** V9.32 记忆服务：CRUD/边界、捕获幂等、召回过滤与注入文本。Mapper 全 Mock。 */
@ExtendWith(MockitoExtension.class)
class MemoryServiceImplTest {

    @Mock private GenMemoryItemMapper itemMapper;
    @Mock private GenMemoryRecallLogMapper logMapper;
    @Mock private GenSpecArtifactMapper specMapper;
    @Mock private GenQualityReportMapper reportMapper;
    @Mock private GenInspectSignatureMapper signatureMapper;
    @Mock private GenInspectTaskMapper inspectTaskMapper;
    @Mock private GenReleaseChainMapper releaseMapper;

    private MemoryServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new MemoryServiceImpl();
        ReflectionTestUtils.setField(service, "itemMapper", itemMapper);
        ReflectionTestUtils.setField(service, "logMapper", logMapper);
        ReflectionTestUtils.setField(service, "specMapper", specMapper);
        ReflectionTestUtils.setField(service, "reportMapper", reportMapper);
        ReflectionTestUtils.setField(service, "signatureMapper", signatureMapper);
        ReflectionTestUtils.setField(service, "inspectTaskMapper", inspectTaskMapper);
        ReflectionTestUtils.setField(service, "releaseMapper", releaseMapper);
        ReflectionTestUtils.setField(service, "vectorizer", new MemoryVectorizer());
    }

    private GenMemoryItem item(long id, String layer, String title, String content) {
        GenMemoryItem i = new GenMemoryItem();
        i.setId(id); i.setProjectId(1L); i.setLayer(layer); i.setKind("MANUAL");
        i.setTitle(title); i.setContentMd(content); i.setTags("测试");
        i.setWeight(BigDecimal.ONE); i.setStatus("ENABLED"); i.setHitCount(0);
        return i;
    }

    @Test
    @DisplayName("详情不存在 → BusinessException 404")
    void detailNotFound() {
        when(itemMapper.selectById(999L)).thenReturn(null);
        assertThrows(BusinessException.class, () -> service.detail(999L));
    }

    @Test
    @DisplayName("启停仅接受 ENABLED/DISABLED")
    void toggleInvalidStatus() {
        when(itemMapper.selectById(9501L)).thenReturn(item(9501L, "FACT", "标题", "正文"));
        assertThrows(BusinessException.class, () -> service.toggle(9501L, new MemoryToggleDTO()));
        MemoryToggleDTO ok = new MemoryToggleDTO();
        ok.setStatus("DISABLED");
        assertEquals(9501L, service.toggle(9501L, ok));
    }

    @Test
    @DisplayName("新增记忆：填默认值并落库返回 id")
    void createItem() {
        MemoryItemDTO dto = new MemoryItemDTO();
        dto.setProjectId(1L); dto.setTitle("新记忆"); dto.setContentMd("正文");
        when(itemMapper.insert(any(GenMemoryItem.class))).thenAnswer(inv -> {
            GenMemoryItem i = inv.getArgument(0); i.setId(9601L); return 1;
        });
        assertEquals(9601L, service.create(dto));
    }

    @Test
    @DisplayName("召回：命中相关 FACT、过滤 DISABLED、无关查询不命中")
    void recallFiltersAndScores() {
        GenMemoryItem fact = item(9501L, "FACT", "金额字段一律按分存储",
                "金额字段统一使用 bigint 按分存储，禁止 double");
        GenMemoryItem off = item(9509L, "FACT", "停用条目：旧版金额方案", "旧版 double 方案已废弃");
        off.setStatus("DISABLED");
        when(itemMapper.selectPage(any(), any())).thenAnswer(inv -> {
            Page<GenMemoryItem> p = new Page<>(1, 2000);
            p.setRecords(List.of(fact, off)); p.setTotal(2); return p;
        });
        when(itemMapper.selectById(9501L)).thenReturn(fact);

        MemoryRecallDTO dto = new MemoryRecallDTO();
        dto.setProjectId(1L); dto.setQuery("金额字段怎么存"); dto.setTopK(5);
        MemoryRecallVO vo = service.recall(dto);
        assertEquals(1, vo.getItems().size());
        assertEquals("9501", vo.getItems().get(0).getId());
        assertTrue(vo.getInjectText().contains("## 项目记忆"));
        assertTrue(vo.getInjectText().contains("相关度："));
        verify(logMapper).insert(any(GenMemoryRecallLog.class));

        MemoryRecallDTO unrelated = new MemoryRecallDTO();
        unrelated.setProjectId(1L); unrelated.setQuery("菜单路径命名规则");
        MemoryRecallVO none = service.recall(unrelated);
        assertTrue(none.getItems().isEmpty());
        assertEquals("", none.getInjectText());
    }

    @Test
    @DisplayName("召回：topK 越界收敛到 20，层过滤生效")
    void recallTopKBound() {
        when(itemMapper.selectPage(any(), any())).thenAnswer(inv -> {
            Page<GenMemoryItem> p = new Page<>(1, 2000);
            p.setRecords(List.of()); p.setTotal(0); return p;
        });
        MemoryRecallDTO dto = new MemoryRecallDTO();
        dto.setProjectId(1L); dto.setQuery("金额"); dto.setTopK(999); dto.setLayers("FACT,EPISODE");
        service.recall(dto);
        org.mockito.ArgumentCaptor<GenMemoryRecallLog> cap = org.mockito.ArgumentCaptor.forClass(GenMemoryRecallLog.class);
        verify(logMapper).insert(cap.capture());
        assertEquals(20, cap.getValue().getTopK());
        assertEquals("FACT,EPISODE", cap.getValue().getLayers());
    }

    @Test
    @DisplayName("捕获：CONSTITUTION 切片入库，重复捕获跳过")
    void captureConstitutionIdempotent() {
        GenSpecArtifact a = new GenSpecArtifact();
        a.setId(9901011L); a.setProjectId(1L);
        a.setArtifactType("CONSTITUTION"); a.setStatus("CONFIRMED"); a.setVersion(1);
        a.setContentMd("## 金额规范\n金额按分存储\n\n## 枚举规范\n三处同步");
        when(specMapper.selectList(any())).thenReturn(List.of(a));
        when(reportMapper.selectList(any())).thenReturn(List.of());
        when(signatureMapper.selectList(any())).thenReturn(List.of());
        when(releaseMapper.selectList(any())).thenReturn(List.of());
        when(itemMapper.selectList(any())).thenReturn(List.of());
        when(itemMapper.insert(any(GenMemoryItem.class))).thenReturn(1);

        MemoryCaptureDTO dto = new MemoryCaptureDTO();
        dto.setProjectId(1L);
        var first = service.capture(dto);
        assertEquals(2, first.getAdded());
        assertEquals(2, first.getConstitutionSlices());

        GenMemoryItem stored1 = item(9501L, "FACT", "金额规范", "金额按分存储");
        stored1.setSourceType("CONSTITUTION"); stored1.setSourceId(9901011L); stored1.setSliceKey("金额规范");
        GenMemoryItem stored2 = item(9502L, "FACT", "枚举规范", "三处同步");
        stored2.setSourceType("CONSTITUTION"); stored2.setSourceId(9901011L); stored2.setSliceKey("枚举规范");
        when(itemMapper.selectList(any())).thenAnswer(inv -> List.of(stored1, stored2));
        var second = service.capture(dto);
        assertEquals(0, second.getAdded());
        assertTrue(second.getSkipped() >= 2);
        verify(itemMapper, times(2)).insert(any(GenMemoryItem.class));
    }
}
