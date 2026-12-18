package com.codegen.service.impl;

import com.codegen.common.exception.BusinessException;
import com.codegen.dto.ReleaseChainCreateDTO;
import com.codegen.dto.ReleaseInspectDTO;
import com.codegen.dto.ReleaseSignDTO;
import com.codegen.entity.GenInspectTask;
import com.codegen.entity.GenQualityReport;
import com.codegen.entity.GenReleaseChain;
import com.codegen.mapper.GenInspectSignatureMapper;
import com.codegen.mapper.GenInspectTaskMapper;
import com.codegen.mapper.GenQualityReportMapper;
import com.codegen.mapper.GenReleaseChainMapper;
import com.codegen.service.InspectService;
import com.codegen.service.QualityGateService;
import com.codegen.vo.GenQualityGateVO;
import com.codegen.vo.InspectRunVO;
import com.codegen.vo.ReleaseChainVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/** V9.30 交付链服务：状态机、卡点顺序强制、签名约束、互斥建链。Mapper 全 Mock。 */
@ExtendWith(MockitoExtension.class)
class ReleaseChainServiceImplTest {

    @Mock private GenReleaseChainMapper chainMapper;
    @Mock private GenQualityReportMapper qualityReportMapper;
    @Mock private GenInspectTaskMapper inspectTaskMapper;
    @Mock private GenInspectSignatureMapper signatureMapper;
    @Mock private QualityGateService qualityGateService;
    @Mock private InspectService inspectService;

    private ReleaseChainServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new ReleaseChainServiceImpl();
        ReflectionTestUtils.setField(service, "chainMapper", chainMapper);
        ReflectionTestUtils.setField(service, "qualityReportMapper", qualityReportMapper);
        ReflectionTestUtils.setField(service, "inspectTaskMapper", inspectTaskMapper);
        ReflectionTestUtils.setField(service, "signatureMapper", signatureMapper);
        ReflectionTestUtils.setField(service, "qualityGateService", qualityGateService);
        ReflectionTestUtils.setField(service, "inspectService", inspectService);
    }

    private GenReleaseChain chain(String status) {
        GenReleaseChain c = new GenReleaseChain();
        c.setId(9401L);
        c.setProjectId(1L);
        c.setChainName("联调链");
        c.setTableIds("101,102");
        c.setStatus(status);
        c.setGateStatus("");
        c.setBlockerCount(0);
        c.setInspectStatus("");
        c.setSignConclusion("");
        c.setSignBy("");
        c.setLastMsg("");
        return c;
    }

    private GenQualityGateVO gate(boolean blocked, int blockers) {
        GenQualityGateVO vo = new GenQualityGateVO();
        vo.setReportId(5001L);
        vo.setStatus(blocked ? GenQualityGateVO.STATUS_FAIL : GenQualityGateVO.STATUS_PASS);
        vo.setBlocked(blocked);
        vo.setBlockerCount(blockers);
        vo.setWarnCount(1);
        vo.setFileCount(13);
        vo.setRuleCount(52);
        return vo;
    }

    private GenInspectTask inspectTask(int pageFail, String status) {
        GenInspectTask t = new GenInspectTask();
        t.setId(9302L);
        t.setProjectId(1L);
        t.setTaskName("出厂巡检");
        t.setBaseUrl("http://127.0.0.1:9040");
        t.setStatus(status);
        t.setPageTotal(5);
        t.setPagePass(5 - pageFail);
        t.setPageFail(pageFail);
        t.setConsoleErr(0);
        t.setEmptyTable(0);
        t.setVisualBreak(0);
        return t;
    }

    // ==================== F-02 创建链 ====================

    @Test
    @DisplayName("创建链：INIT 落库，同项目无未完结链")
    void createOk() {
        when(chainMapper.selectCount(any())).thenReturn(0L);
        doAnswer(inv -> {
            GenReleaseChain c = inv.getArgument(0);
            c.setId(9401L);
            return 1;
        }).when(chainMapper).insert(any(GenReleaseChain.class));

        ReleaseChainCreateDTO dto = new ReleaseChainCreateDTO();
        dto.setProjectId(1L);
        dto.setChainName("村务出厂联调");
        dto.setTableIds(List.of(101L, 102L));

        Long id = service.create(dto);

        assertEquals(9401L, id);
        ArgumentCaptor<GenReleaseChain> captor = ArgumentCaptor.forClass(GenReleaseChain.class);
        verify(chainMapper).insert(captor.capture());
        assertEquals(GenReleaseChain.STATUS_INIT, captor.getValue().getStatus());
        assertEquals("101,102", captor.getValue().getTableIds());
    }

    @Test
    @DisplayName("同项目存在未完结链：新建返回 400")
    void createBlockedByUnfinished() {
        when(chainMapper.selectCount(any())).thenReturn(1L);
        ReleaseChainCreateDTO dto = new ReleaseChainCreateDTO();
        dto.setProjectId(1L);
        dto.setChainName("第二条链");

        BusinessException ex = assertThrows(BusinessException.class, () -> service.create(dto));
        assertTrue(ex.getMessage().contains("未完结"));
        verify(chainMapper, never()).insert(any(GenReleaseChain.class));
    }

    // ==================== F-03 门禁卡点 ====================

    @Test
    @DisplayName("门禁 PASS：链 INIT→GATE_PASS，报告 id 与时间落链")
    void gatePass() {
        GenReleaseChain c = chain(GenReleaseChain.STATUS_INIT);
        when(chainMapper.selectById(9401L)).thenReturn(c);
        when(qualityGateService.run(anyList())).thenReturn(gate(false, 0));

        GenQualityGateVO vo = service.runGate(9401L, null);

        assertFalse(vo.isBlocked());
        assertEquals(GenReleaseChain.STATUS_GATE_PASS, c.getStatus());
        assertEquals("PASS", c.getGateStatus());
        assertEquals(5001L, c.getGateReportId());
        assertNotNull(c.getGateTime());
        assertTrue(c.getLastMsg().contains("门禁通过"));
    }

    @Test
    @DisplayName("门禁 BLOCKER：链停 GATE_FAIL，blockerCount 落链，可重跑")
    void gateFailBlocks() {
        GenReleaseChain c = chain(GenReleaseChain.STATUS_INIT);
        when(chainMapper.selectById(9401L)).thenReturn(c);
        when(qualityGateService.run(anyList())).thenReturn(gate(true, 3));

        service.runGate(9401L, null);

        assertEquals(GenReleaseChain.STATUS_GATE_FAIL, c.getStatus());
        assertEquals(3, c.getBlockerCount());
        assertTrue(c.getLastMsg().contains("3 个 BLOCKER"));
    }

    @Test
    @DisplayName("表清单为空：门禁卡点 400，不调门禁服务")
    void gateNeedsTables() {
        GenReleaseChain c = chain(GenReleaseChain.STATUS_INIT);
        c.setTableIds("");
        when(chainMapper.selectById(9401L)).thenReturn(c);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.runGate(9401L, null));
        assertTrue(ex.getMessage().contains("tableIds"));
        verify(qualityGateService, never()).run(anyList());
    }

    @Test
    @DisplayName("终态链禁跑门禁：SIGNED 返回 400")
    void gateRejectedOnSigned() {
        when(chainMapper.selectById(9401L)).thenReturn(chain(GenReleaseChain.STATUS_SIGNED));
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.runGate(9401L, List.of(101L)));
        assertTrue(ex.getMessage().contains("终态"));
    }

    // ==================== F-04 巡检卡点 ====================

    @Test
    @DisplayName("卡点顺序强制：INIT 链直接跑巡检返回 400")
    void inspectRequiresGatePass() {
        when(chainMapper.selectById(9401L)).thenReturn(chain(GenReleaseChain.STATUS_INIT));
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.runInspect(9401L, new ReleaseInspectDTO()));
        assertTrue(ex.getMessage().contains("GATE_PASS"));
        verify(inspectService, never()).run(any());
    }

    @Test
    @DisplayName("巡检全 PASS：链 GATE_PASS→INSPECT_PASS")
    void inspectAllPass() {
        GenReleaseChain c = chain(GenReleaseChain.STATUS_GATE_PASS);
        when(chainMapper.selectById(9401L)).thenReturn(c);
        when(inspectTaskMapper.selectById(9302L))
                .thenReturn(inspectTask(0, GenInspectTask.STATUS_SUCCESS))
                .thenReturn(inspectTask(0, GenInspectTask.STATUS_SUCCESS));
        when(inspectService.run(any()))
                .thenAnswer(inv -> new InspectRunVO());

        ReleaseInspectDTO dto = new ReleaseInspectDTO();
        dto.setTaskId(9302L);
        ReleaseChainVO.InspectSummary s = service.runInspect(9401L, dto);

        assertEquals(GenReleaseChain.STATUS_INSPECT_PASS, c.getStatus());
        assertEquals("PASS", c.getInspectStatus());
        assertEquals(9302L, s.getTaskId());
        assertTrue(c.getLastMsg().contains("巡检通过"));
    }

    @Test
    @DisplayName("巡检存在失败页：链停 GATE_PASS，inspectStatus=FAIL 可重试")
    void inspectHasFailures() {
        GenReleaseChain c = chain(GenReleaseChain.STATUS_GATE_PASS);
        when(chainMapper.selectById(9401L)).thenReturn(c);
        GenInspectTask failed = inspectTask(2, GenInspectTask.STATUS_SUCCESS);
        when(inspectTaskMapper.selectById(9302L)).thenReturn(failed).thenReturn(failed);
        when(inspectService.run(any())).thenAnswer(inv -> new InspectRunVO());

        ReleaseInspectDTO dto = new ReleaseInspectDTO();
        dto.setTaskId(9302L);
        service.runInspect(9401L, dto);

        assertEquals(GenReleaseChain.STATUS_GATE_PASS, c.getStatus());
        assertEquals("FAIL", c.getInspectStatus());
        assertTrue(c.getLastMsg().contains("巡检未通过"));
    }

    @Test
    @DisplayName("巡检任务 FAILED（浏览器未启动）：inspectStatus=PENDING，链可重试")
    void inspectTaskFailedStaysRetryable() {
        GenReleaseChain c = chain(GenReleaseChain.STATUS_GATE_PASS);
        c.setInspectTaskId(null);
        when(chainMapper.selectById(9401L)).thenReturn(c);
        GenInspectTask t = inspectTask(0, GenInspectTask.STATUS_FAILED);
        t.setErrorMsg("Chrome 调试端口未就绪");
        when(inspectTaskMapper.selectById(anyLong())).thenReturn(t).thenReturn(t);
        when(inspectService.run(any())).thenAnswer(inv -> new InspectRunVO());
        when(inspectService.createTask(any())).thenReturn(9302L);

        ReleaseInspectDTO dto = new ReleaseInspectDTO();
        ReleaseInspectDTO.TaskSpec spec = new ReleaseInspectDTO.TaskSpec();
        spec.setProjectId(1L);
        spec.setTaskName("新任务");
        spec.setBaseUrl("http://127.0.0.1:9040");
        ReleaseInspectDTO.PageItem item = new ReleaseInspectDTO.PageItem();
        item.setPagePath("/a");
        spec.setPages(List.of(item));
        dto.setTask(spec);

        service.runInspect(9401L, dto);

        assertEquals("PENDING", c.getInspectStatus());
        assertEquals(GenReleaseChain.STATUS_GATE_PASS, c.getStatus());
        assertTrue(c.getLastMsg().contains("待重试"));
        verify(inspectService).createTask(any());
    }

    // ==================== F-05 签名卡点 ====================

    @Test
    @DisplayName("PASS 签名要求 INSPECT_PASS：GATE_PASS 链签 PASS 返回 400")
    void signPassRequiresInspectPass() {
        when(chainMapper.selectById(9401L)).thenReturn(chain(GenReleaseChain.STATUS_GATE_PASS));
        ReleaseSignDTO dto = new ReleaseSignDTO();
        dto.setConclusion("PASS");

        BusinessException ex = assertThrows(BusinessException.class, () -> service.sign(9401L, dto));
        assertTrue(ex.getMessage().contains("INSPECT_PASS"));
        verify(inspectService, never()).sign(any());
    }

    @Test
    @DisplayName("三卡点全过后 PASS 签名成功：复用 InspectService.sign，链转 SIGNED")
    void signPassOk() {
        GenReleaseChain c = chain(GenReleaseChain.STATUS_INSPECT_PASS);
        c.setInspectTaskId(9302L);
        when(chainMapper.selectById(9401L)).thenReturn(c);
        when(inspectService.sign(any())).thenReturn(9331L);

        ReleaseSignDTO dto = new ReleaseSignDTO();
        dto.setConclusion("PASS");
        dto.setOpinion("同意出厂");
        dto.setSignBy("admin");

        Long sigId = service.sign(9401L, dto);

        assertEquals(9331L, sigId);
        assertEquals(GenReleaseChain.STATUS_SIGNED, c.getStatus());
        assertEquals(9331L, c.getSignatureId());
        assertEquals("PASS", c.getSignConclusion());
        ArgumentCaptor<com.codegen.dto.InspectSignatureDTO> captor =
                ArgumentCaptor.forClass(com.codegen.dto.InspectSignatureDTO.class);
        verify(inspectService).sign(captor.capture());
        assertEquals(9302L, captor.getValue().getTaskId());
    }

    @Test
    @DisplayName("REJECT 在任意未签名态允许：GATE_FAIL 链可签 REJECT")
    void signRejectFromGateFail() {
        GenReleaseChain c = chain(GenReleaseChain.STATUS_GATE_FAIL);
        c.setInspectTaskId(9302L);
        when(chainMapper.selectById(9401L)).thenReturn(c);
        when(inspectService.sign(any())).thenReturn(9332L);

        ReleaseSignDTO dto = new ReleaseSignDTO();
        dto.setConclusion("REJECT");
        dto.setOpinion("门禁未过，打回");

        service.sign(9401L, dto);

        assertEquals(GenReleaseChain.STATUS_REJECTED, c.getStatus());
        assertEquals("REJECT", c.getSignConclusion());
    }

    @Test
    @DisplayName("重复签名：SIGNED 链再签返回 400")
    void signTwiceRejected() {
        GenReleaseChain c = chain(GenReleaseChain.STATUS_SIGNED);
        when(chainMapper.selectById(9401L)).thenReturn(c);
        ReleaseSignDTO dto = new ReleaseSignDTO();
        dto.setConclusion("PASS");

        BusinessException ex = assertThrows(BusinessException.class, () -> service.sign(9401L, dto));
        assertTrue(ex.getMessage().contains("终态"));
    }
}
