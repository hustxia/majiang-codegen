package com.codegen.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.codegen.dto.WorkbenchDTO;
import com.codegen.entity.GenLicense;
import com.codegen.entity.GenReviewComment;
import com.codegen.entity.GenTeamMember;
import com.codegen.vo.WorkbenchVO.RunDetailVO;
import com.codegen.vo.WorkbenchVO.DashboardVO;
import com.codegen.vo.WorkbenchVO.SendBackVO;
import org.springframework.core.io.Resource;

import java.util.List;

/**
 * AI 生成工作台服务（V7.30 M3.3 / V9.35 / V9.37 AI 辅助）。
 *
 * <p>编排只做状态机与转发：生成调 {@link GenPipelineService}，门禁调
 * {@link QualityGateService}，巡检/签名复用 {@link InspectService}，
 * 对账调 {@link GenConvergeService}，不重写任何业务。
 *
 * <p>V9.37 新增：卡点 AI suggestion、SPEC 记忆召回、MCP 编排工具、验收报告导出。
 */
public interface WorkbenchService {

    /** F-01 创建运行（生成 8 步阶段行，INIT 态） */
    Long createRun(WorkbenchDTO.RunCreateDTO dto);

    /** F-02 运行分页 */
    Page<com.codegen.entity.GenWorkbenchRun> runPage(WorkbenchDTO.PageDTO dto);

    /** F-03 运行详情（含 8 阶段） */
    RunDetailVO runDetail(Long id);

    /** F-04 启动编排：从 SPEC 顺序推进到第一个非自动卡点 */
    RunDetailVO start(Long id);

    /** F-05 护栏卡点人工确认 */
    RunDetailVO confirmGuardrail(Long id, String remark);

    /** F-06 门禁卡点人工复核（APPROVE/REJECT） */
    RunDetailVO approveGate(Long id, WorkbenchDTO.GateApproveDTO dto);

    /** F-07 验收签名卡点（人工确认后交付完成） */
    RunDetailVO sign(Long id, WorkbenchDTO.SignDTO dto);

    /** F-08 停止运行 */
    void stop(Long id);

    /** F-09 评论分页 */
    Page<GenReviewComment> commentPage(WorkbenchDTO.CommentPageDTO dto);

    /** F-10 发表评论（行级引用 + @人） */
    Long addComment(WorkbenchDTO.CommentDTO dto);

    /** F-11 回发 Agent（组织反馈摘要，置 SENT） */
    SendBackVO sendBack(Long commentId);

    /** F-12 标记评论已解决 */
    void resolveComment(Long commentId);

    /** F-13 团队成员列表 */
    List<GenTeamMember> members();

    /** F-14 Dashboard 汇总 */
    DashboardVO dashboard(Long projectId);

    /** F-15 授权信息 */
    GenLicense license();

    /** F-16 更新授权（席位/状态/功能） */
    void updateLicense(Long id, WorkbenchDTO.LicenseDTO dto);

    /** V9.37 验收报告导出（ZIP） */
    Resource exportReport(Long runId);
}
