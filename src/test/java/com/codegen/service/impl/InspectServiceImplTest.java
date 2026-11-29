package com.codegen.service.impl;

import com.codegen.common.exception.BusinessException;
import com.codegen.dto.InspectRunDTO;
import com.codegen.dto.InspectSignatureDTO;
import com.codegen.entity.GenInspectPage;
import com.codegen.entity.GenInspectTask;
import com.codegen.mapper.GenInspectBaselineMapper;
import com.codegen.mapper.GenInspectPageMapper;
import com.codegen.mapper.GenInspectSignatureMapper;
import com.codegen.mapper.GenInspectTaskMapper;
import com.codegen.service.InspectExecutor;
import com.codegen.vo.InspectRunVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** V9.29 验收巡检服务：dryRun、签名不可重跑、错误判定、汇总口径。Mapper 全 Mock。 */
@ExtendWith(MockitoExtension.class)
class InspectServiceImplTest {

    @Mock private GenInspectTaskMapper taskMapper;
    @Mock private GenInspectPageMapper pageMapper;
    @Mock private GenInspectBaselineMapper baselineMapper;
    @Mock private GenInspectSignatureMapper signatureMapper;
    @Mock private InspectExecutor executor;

    private InspectServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new InspectServiceImpl();
        ReflectionTestUtils.setField(service, "taskMapper", taskMapper);
        ReflectionTestUtils.setField(service, "pageMapper", pageMapper);
        ReflectionTestUtils.setField(service, "baselineMapper", baselineMapper);
        ReflectionTestUtils.setField(service, "signatureMapper", signatureMapper);
        ReflectionTestUtils.setField(service, "executor", executor);
    }

    private GenInspectTask task() {
        GenInspectTask t = new GenInspectTask();
        t.setId(9301L);
        t.setProjectId(1L);
        t.setTaskName("村务系统验收");
        t.setBaseUrl("http://127.0.0.1:9040");
        t.setThreshold(new BigDecimal("0.1500"));
        t.setStatus(GenInspectTask.STATUS_PENDING);
        return t;
    }

    private GenInspectPage page(long id, String path) {
        GenInspectPage p = new GenInspectPage();
        p.setId(id); p.setTaskId(9301L); p.setPagePath(path); p.setPageName("页" + id);
        p.setStatus(GenInspectPage.STATUS_PENDING);
        return p;
    }

    @Test
    @DisplayName("dryRun：返回页面清单，不启动浏览器、不改任务状态")
    void dryRunNoWrite() {
        when(taskMapper.selectById(9301L)).thenReturn(task());
        when(pageMapper.selectList(any())).thenReturn(List.of(page(1L, "/a"), page(2L, "/b")));
        InspectRunDTO dto = new InspectRunDTO();
        dto.setTaskId(9301L);
        dto.setDryRun(true);

        InspectRunVO vo = service.run(dto);

        assertEquals(2, vo.getPageTotal());
        assertTrue(vo.getDryRun());
        assertEquals(2, vo.getPages().size());
        verify(executor, never()).inspect(any(), any(), any(), any());
        verify(taskMapper, never()).updateById(any(GenInspectTask.class));
    }

    @Test
    @DisplayName("签名后不可重跑：抛 BusinessException")
    void signedTaskCannotRerun() {
        GenInspectTask t = task();
        t.setConclusion(GenInspectTask.CONCLUSION_PASS);
        when(taskMapper.selectById(9301L)).thenReturn(t);
        InspectRunDTO dto = new InspectRunDTO();
        dto.setTaskId(9301L);

        assertThrows(BusinessException.class, () -> service.run(dto));
        verify(executor, never()).inspect(any(), any(), any(), any());
    }

    @Test
    @DisplayName("签名：PASS 落库并回填任务，重复签名被拒")
    void signAndRejectDuplicate() {
        GenInspectTask t = task();
        when(taskMapper.selectById(9301L)).thenReturn(t);
        InspectSignatureDTO dto = new InspectSignatureDTO();
        dto.setTaskId(9301L);
        dto.setConclusion("PASS");
        dto.setOpinion("验收通过");
        dto.setSignBy("admin");

        // Mockito 的 insert 不会回填雪花ID，返回 null 属正常；验业务副作用而非 id
        service.sign(dto);
        assertEquals("PASS", t.getConclusion());
        assertEquals("admin", t.getSignBy());
        verify(signatureMapper).insert(any());
        verify(taskMapper).updateById(t);

        // 第二次：任务已有 conclusion → 拒绝
        assertThrows(BusinessException.class, () -> service.sign(dto));
        verify(signatureMapper, times(1)).insert(any());
    }

    @Test
    @DisplayName("签名结论非法：抛 BusinessException")
    void signInvalidConclusion() {
        when(taskMapper.selectById(9301L)).thenReturn(task());
        InspectSignatureDTO dto = new InspectSignatureDTO();
        dto.setTaskId(9301L);
        dto.setConclusion("MAYBE");
        assertThrows(BusinessException.class, () -> service.sign(dto));
        verify(signatureMapper, never()).insert(any());
    }

    @Test
    @DisplayName("本地库观测：四类错误任一>0 判 FAIL（httpErrors也算）")
    void observationErrorHit() throws Exception {
        // 通过反射调用私有 applyObservation 验证判定口径
        java.lang.reflect.Method m = InspectServiceImpl.class.getDeclaredMethod(
                "applyObservation", GenInspectTask.class, GenInspectPage.class, InspectExecutor.PageObservation.class);
        m.setAccessible(true);

        GenInspectTask t = task();
        GenInspectPage p = page(1L, "/order");

        InspectExecutor.PageObservation obs = new InspectExecutor.PageObservation();
        obs.scriptOk = true;
        obs.httpErr = 1; // 只有 http 错误；脚本 ok 字段可能仍为 true，但必须判 FAIL
        when(baselineMapper.selectOne(any())).thenReturn(null);
        when(executor.compare(any(), any(), any())).thenReturn(new InspectExecutor.VisualResult());

        m.invoke(service, t, p, obs);
        assertEquals(GenInspectPage.STATUS_FAIL, p.getStatus());
        assertEquals(1, p.getHttpErr());
    }

    @Test
    @DisplayName("本地库观测：无错误+有基线+差异<=阈值 → PASS；差异>阈值 → FAIL")
    void observationVisualBoundary() throws Exception {
        java.lang.reflect.Method m = InspectServiceImpl.class.getDeclaredMethod(
                "applyObservation", GenInspectTask.class, GenInspectPage.class, InspectExecutor.PageObservation.class);
        m.setAccessible(true);

        com.codegen.entity.GenInspectBaseline b = new com.codegen.entity.GenInspectBaseline();
        b.setProjectId(1L); b.setPagePath("/x"); b.setScreenshot("inspect/baseline/x.png");
        when(baselineMapper.selectOne(any())).thenReturn(b);

        // 差异 = 阈值，严格大于才判崩坏 → PASS
        GenInspectPage p1 = page(1L, "/x");
        InspectExecutor.PageObservation o1 = new InspectExecutor.PageObservation();
        o1.scriptOk = true;
        InspectExecutor.VisualResult vr1 = new InspectExecutor.VisualResult();
        vr1.diff = new BigDecimal("0.1500"); vr1.broken = false; // 等于阈值不崩坏
        when(executor.compare(any(), any(), any())).thenReturn(vr1);
        m.invoke(service, task(), p1, o1);
        assertEquals(GenInspectPage.STATUS_PASS, p1.getStatus());

        // 差异 > 阈值 → FAIL + visualBreak
        GenInspectPage p2 = page(2L, "/x");
        InspectExecutor.PageObservation o2 = new InspectExecutor.PageObservation();
        o2.scriptOk = true;
        InspectExecutor.VisualResult vr2 = new InspectExecutor.VisualResult();
        vr2.diff = new BigDecimal("0.4200"); vr2.broken = true;
        when(executor.compare(any(), any(), any())).thenReturn(vr2);
        m.invoke(service, task(), p2, o2);
        assertEquals(GenInspectPage.STATUS_FAIL, p2.getStatus());
        assertTrue(p2.getVisualBreak());
    }
}
