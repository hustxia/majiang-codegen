package com.codegen.service;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.codegen.common.exception.BusinessException;
import com.codegen.dto.WorkbenchDTO;
import com.codegen.entity.GenConvergeReport;
import com.codegen.entity.GenReviewComment;
import com.codegen.entity.GenWorkbenchRun;
import com.codegen.entity.GenWorkbenchStage;
import com.codegen.mapper.GenLicenseMapper;
import com.codegen.mapper.GenReviewCommentMapper;
import com.codegen.mapper.GenSpecArtifactMapper;
import com.codegen.mapper.GenTeamMemberMapper;
import com.codegen.mapper.GenWorkbenchRunMapper;
import com.codegen.mapper.GenWorkbenchStageMapper;
import com.codegen.service.impl.WorkbenchServiceImpl;
import com.codegen.vo.WorkbenchVO.DashboardVO;
import com.codegen.vo.WorkbenchVO.RunDetailVO;
import com.codegen.vo.WorkbenchVO.SendBackVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** V9.35 AI 生成工作台单测（编排状态机/人工卡点/评论回发/Dashboard） */
class WorkbenchServiceTest {

    private GenWorkbenchRunMapper runMapper;
    private GenWorkbenchStageMapper stageMapper;
    private GenReviewCommentMapper commentMapper;
    private GenTeamMemberMapper memberMapper;
    private GenLicenseMapper licenseMapper;
    private GenSpecArtifactMapper specArtifactMapper;
    private WorkbenchServiceImpl service;

    @BeforeEach
    void setUp() {
        runMapper = mock(GenWorkbenchRunMapper.class);
        stageMapper = mock(GenWorkbenchStageMapper.class);
        commentMapper = mock(GenReviewCommentMapper.class);
        memberMapper = mock(GenTeamMemberMapper.class);
        licenseMapper = mock(GenLicenseMapper.class);
        specArtifactMapper = mock(GenSpecArtifactMapper.class);
        service = new WorkbenchServiceImpl();
        inject(service, "runMapper", runMapper);
        inject(service, "stageMapper", stageMapper);
        inject(service, "commentMapper", commentMapper);
        inject(service, "memberMapper", memberMapper);
        inject(service, "licenseMapper", licenseMapper);
        inject(service, "specArtifactMapper", specArtifactMapper);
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

    private GenWorkbenchRun run(long id, String status) {
        GenWorkbenchRun r = new GenWorkbenchRun();
        r.setId(id);
        r.setRunNo("WBTEST" + id);
        r.setRunName("测试运行");
        r.setProjectId(1L);
        r.setStatus(status);
        r.setCurrentStage("");
        r.setGuardrailHits(0);
        r.setGateBlocker(0);
        r.setGateRemark("");
        r.setInspectStatus("");
        r.setConvergeStatus("");
        r.setTableIds("");
        r.setInspectJson("");
        r.setLastMsg("");
        return r;
    }

    private GenWorkbenchStage stage(long id, long runId, String key, int order, int humanGate, String status) {
        GenWorkbenchStage s = new GenWorkbenchStage();
        s.setId(id);
        s.setRunId(runId);
        s.setStageKey(key);
        s.setStageName(key);
        s.setStageOrder(order);
        s.setIsHumanGate(humanGate);
        s.setStatus(status);
        s.setMessage("");
        s.setRefDesc("");
        return s;
    }

    private void stubStages(long runId, List<GenWorkbenchStage> stages) {
        when(stageMapper.selectList(any())).thenReturn(stages);
    }

    /** T1 创建运行：生成 8 步阶段行，INIT 态 */
    @Test
    void createRun_generates8Stages() {
        WorkbenchDTO.RunCreateDTO dto = new WorkbenchDTO.RunCreateDTO();
        dto.setRunName("网格化事件处置 · 出厂编排");
        dto.setProjectId(1L);
        dto.setTableIds(List.of(1L, 2L));
        when(runMapper.insert(any(GenWorkbenchRun.class))).thenAnswer(inv -> {
            inv.getArgument(0, GenWorkbenchRun.class).setId(100L);
            return 1;
        });
        Long id = service.createRun(dto);
        assertEquals(100L, id);
        verify(stageMapper, times(8)).insert(any(GenWorkbenchStage.class));
    }

    /** T2 启动编排：无 SPEC、无流水线、无表 → SPEC/GENERATE/GATE SKIPPED，停在护栏卡点 */
    @Test
    void start_stopsAtGuardrailGate() {
        GenWorkbenchRun r = run(200L, GenWorkbenchRun.ST_INIT);
        when(runMapper.selectById(200L)).thenReturn(r);
        stubStages(200L, List.of(
                stage(1, 200, "SPEC", 1, 0, GenWorkbenchStage.S_PENDING),
                stage(2, 200, "GUARDRAIL", 2, 1, GenWorkbenchStage.S_PENDING),
                stage(3, 200, "GENERATE", 3, 0, GenWorkbenchStage.S_PENDING)));
        // spec 查询无 CONFIRMED 工件
        when(specArtifactMapper.selectOne(any())).thenReturn(null);

        RunDetailVO vo = service.start(200L);
        assertEquals(GenWorkbenchRun.ST_WAIT_GUARD, vo.getStatus());
        assertEquals("GUARDRAIL", vo.getCurrentStage());
    }

    /** T3 护栏确认后推进到门禁卡点（WAIT_GATE） */
    @Test
    void confirmGuardrail_advancesToGate() {
        GenWorkbenchRun r = run(300L, GenWorkbenchRun.ST_WAIT_GUARD);
        when(runMapper.selectById(300L)).thenReturn(r);
        when(stageMapper.selectOne(any())).thenReturn(
                stage(2, 300, "GUARDRAIL", 2, 1, GenWorkbenchStage.S_WAIT_HUMAN));
        stubStages(300L, List.of(
                stage(1, 300, "SPEC", 1, 0, GenWorkbenchStage.S_PASS),
                stage(2, 300, "GUARDRAIL", 2, 1, GenWorkbenchStage.S_PASS),
                stage(3, 300, "GENERATE", 3, 0, GenWorkbenchStage.S_SKIPPED),
                stage(4, 300, "POLISH", 4, 0, GenWorkbenchStage.S_PASS),
                stage(5, 300, "GATE", 5, 1, GenWorkbenchStage.S_PENDING)));

        RunDetailVO vo = service.confirmGuardrail(300L, "护栏规则确认无误");
        assertEquals("CONFIRMED", vo.getGuardrailStatus());
        assertEquals(1, vo.getGuardrailHits());
        assertEquals(GenWorkbenchRun.ST_WAIT_GATE, vo.getStatus());
    }

    /** T4 门禁人工放行后推进到签名卡点（WAIT_SIGN） */
    @Test
    void approveGate_advancesToSign() {
        GenWorkbenchRun r = run(400L, GenWorkbenchRun.ST_WAIT_GATE);
        r.setGateBlocker(2);
        when(runMapper.selectById(400L)).thenReturn(r);
        when(stageMapper.selectOne(any())).thenReturn(
                stage(5, 400, "GATE", 5, 1, GenWorkbenchStage.S_WAIT_HUMAN));
        stubStages(400L, List.of(
                stage(1, 400, "SPEC", 1, 0, GenWorkbenchStage.S_PASS),
                stage(2, 400, "GUARDRAIL", 2, 1, GenWorkbenchStage.S_PASS),
                stage(3, 400, "GENERATE", 3, 0, GenWorkbenchStage.S_SKIPPED),
                stage(4, 400, "POLISH", 4, 0, GenWorkbenchStage.S_PASS),
                stage(5, 400, "GATE", 5, 1, GenWorkbenchStage.S_PASS),
                stage(6, 400, "INSPECT", 6, 0, GenWorkbenchStage.S_SKIPPED),
                stage(7, 400, "CONVERGE", 7, 0, GenWorkbenchStage.S_SKIPPED),
                stage(8, 400, "SIGN", 8, 1, GenWorkbenchStage.S_PENDING)));

        WorkbenchDTO.GateApproveDTO dto = new WorkbenchDTO.GateApproveDTO();
        dto.setAction("APPROVE");
        dto.setRemark("2 阻断为既有债务，豁免放行");
        RunDetailVO vo = service.approveGate(400L, dto);
        assertEquals(GenWorkbenchRun.ST_WAIT_SIGN, vo.getStatus());
        assertEquals("SIGN", vo.getCurrentStage());
    }

    /** T5 签名后 SUCCESS，人日落库 */
    @Test
    void sign_setsSuccessAndManDay() {
        GenWorkbenchRun r = run(500L, GenWorkbenchRun.ST_WAIT_SIGN);
        when(runMapper.selectById(500L)).thenReturn(r);
        when(stageMapper.selectOne(any())).thenReturn(
                stage(8, 500, "SIGN", 8, 1, GenWorkbenchStage.S_WAIT_HUMAN));
        stubStages(500L, List.of());

        WorkbenchDTO.SignDTO dto = new WorkbenchDTO.SignDTO();
        dto.setSignBy("林工");
        dto.setOpinion("验收通过");
        dto.setManDayUsed(9);
        RunDetailVO vo = service.sign(500L, dto);
        assertEquals(GenWorkbenchRun.ST_SUCCESS, vo.getStatus());
        assertEquals(9, vo.getManDayUsed());
    }

    /** T6 状态守卫：INIT 态不可直接签名 */
    @Test
    void sign_rejectsWrongState() {
        when(runMapper.selectById(600L)).thenReturn(run(600L, GenWorkbenchRun.ST_INIT));
        WorkbenchDTO.SignDTO dto = new WorkbenchDTO.SignDTO();
        dto.setSignBy("林工");
        // 审查 A-1：状态校验改抛 BusinessException(400)，不再误报 500 系统异常
        assertEquals(400, assertThrows(BusinessException.class,
                () -> service.sign(600L, dto)).getCode());
    }

    /** T7 回发 Agent：同 run 未解决评论全部置 SENT 并带回复摘要 */
    @Test
    void sendBack_marksAllOpenComments() {
        GenReviewComment c1 = new GenReviewComment();
        c1.setId(9001L);
        c1.setRunId(700L);
        c1.setStatus(GenReviewComment.C_OPEN);
        GenReviewComment c2 = new GenReviewComment();
        c2.setId(9002L);
        c2.setRunId(700L);
        c2.setStatus(GenReviewComment.C_RESOLVED);
        when(commentMapper.selectById(9001L)).thenReturn(c1);
        when(commentMapper.selectList(any())).thenReturn(List.of(c1));

        SendBackVO vo = service.sendBack(9001L);
        assertEquals(1, vo.getTaskCount());
        assertEquals("SENT", vo.getStatus());
        verify(commentMapper, times(1)).updateById(any(GenReviewComment.class));
    }

    /** T8 Dashboard：状态计数 + 复用率（manDay 9 基准 15 → 60%） */
    @Test
    void dashboard_countsAndReuseRate() {
        GenWorkbenchRun success = run(800L, GenWorkbenchRun.ST_SUCCESS);
        success.setManDayUsed(9);
        when(runMapper.selectList(any())).thenReturn(List.of(success));
        when(stageMapper.selectList(any())).thenReturn(List.of(
                stage(1, 800, "GUARDRAIL", 2, 1, GenWorkbenchStage.S_PASS),
                stage(2, 800, "GATE", 5, 1, GenWorkbenchStage.S_PASS),
                stage(3, 800, "SIGN", 8, 1, GenWorkbenchStage.S_PASS)));
        when(commentMapper.selectCount(any())).thenReturn(3L, 2L);
        when(memberMapper.selectCount(any())).thenReturn(3L);
        when(licenseMapper.selectOne(any())).thenReturn(null);

        DashboardVO vo = service.dashboard(1L);
        assertEquals(1L, vo.getRunTotal());
        assertEquals(1L, vo.getRunSuccess());
        assertEquals(3L, vo.getHumanGateHits());
        assertEquals(60.0, vo.getReuseRate());
        assertEquals(15, vo.getBaselineManDay());
    }

    /** 审查 C-9：巡检 token/cookie 加密入库，详情接口只回显 *** */
    @Test
    void inspectCredentialsAreSealedOnWriteAndMaskedOnRead() {
        inject(service, "objectMapper", new com.fasterxml.jackson.databind.ObjectMapper());
        inject(service, "inspectSecretKey", "test-secret-key-32-bytes-for-aes-gcm!!");

        WorkbenchDTO.RunCreateDTO dto = new WorkbenchDTO.RunCreateDTO();
        dto.setRunName("凭证脱敏测试");
        dto.setProjectId(1L);
        dto.setInspectJson("{\"baseUrl\":\"http://localhost:8090\",\"token\":\"SECRET-TOKEN\","
                + "\"cookie\":\"SECRET-COOKIE\",\"pages\":[]}");

        service.createRun(dto);
        org.mockito.ArgumentCaptor<GenWorkbenchRun> captor =
                org.mockito.ArgumentCaptor.forClass(GenWorkbenchRun.class);
        verify(runMapper).insert(captor.capture());
        String stored = captor.getValue().getInspectJson();
        assertFalse(stored.contains("SECRET-TOKEN"), "明文 token 不应入库");
        assertFalse(stored.contains("SECRET-COOKIE"), "明文 cookie 不应入库");
        assertTrue(stored.contains("enc:"), "凭证应以密文形式入库");

        when(runMapper.selectById(captor.getValue().getId())).thenReturn(captor.getValue());
        String detail = service.runDetail(captor.getValue().getId()).getInspectJson();
        assertTrue(detail.contains("***"), "详情接口应脱敏回显");
        assertFalse(detail.contains("enc:"), "密文也不应回显前端");
    }
}
