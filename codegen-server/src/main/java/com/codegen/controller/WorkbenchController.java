package com.codegen.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.codegen.common.result.Result;
import com.codegen.dto.WorkbenchDTO;
import com.codegen.entity.GenLicense;
import com.codegen.entity.GenReviewComment;
import com.codegen.entity.GenTeamMember;
import com.codegen.entity.GenWorkbenchRun;
import com.codegen.service.WorkbenchService;
import com.codegen.vo.WorkbenchVO.DashboardVO;
import com.codegen.vo.WorkbenchVO.RunDetailVO;
import com.codegen.vo.WorkbenchVO.SendBackVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** V7.30 M3.3 AI 生成工作台（V9.35），路径族 /gen/workbench */
@Tag(name = "AI生成工作台", description = "全流程编排 + 3 人工卡点 + 团队协作 + Dashboard + License")
@RestController
@RequestMapping("/gen/workbench")
public class WorkbenchController {

    @Autowired private WorkbenchService workbenchService;

    @Operation(summary = "创建运行")
    @PostMapping("/run")
    public Result<String> createRun(@RequestBody @Valid WorkbenchDTO.RunCreateDTO dto) {
        return Result.ok(String.valueOf(workbenchService.createRun(dto)));
    }

    @Operation(summary = "运行分页")
    @PostMapping("/run/page")
    public Result<Page<GenWorkbenchRun>> runPage(@RequestBody WorkbenchDTO.PageDTO dto) {
        return Result.ok(workbenchService.runPage(dto));
    }

    @Operation(summary = "运行详情（含 8 阶段）")
    @GetMapping("/run/{id}")
    public Result<RunDetailVO> runDetail(@PathVariable Long id) {
        return Result.ok(workbenchService.runDetail(id));
    }

    @Operation(summary = "启动编排")
    @PostMapping("/run/{id}/start")
    public Result<RunDetailVO> start(@PathVariable Long id) {
        return Result.ok(workbenchService.start(id));
    }

    @Operation(summary = "护栏卡点确认")
    @PostMapping("/run/{id}/guardrail/confirm")
    public Result<RunDetailVO> confirmGuardrail(@PathVariable Long id,
                                                @RequestParam(required = false) String remark) {
        return Result.ok(workbenchService.confirmGuardrail(id, remark));
    }

    @Operation(summary = "门禁卡点复核（APPROVE/REJECT）")
    @PostMapping("/run/{id}/gate/approve")
    public Result<RunDetailVO> approveGate(@PathVariable Long id, @RequestBody @Valid WorkbenchDTO.GateApproveDTO dto) {
        return Result.ok(workbenchService.approveGate(id, dto));
    }

    @Operation(summary = "验收签名")
    @PostMapping("/run/{id}/sign")
    public Result<RunDetailVO> sign(@PathVariable Long id, @RequestBody @Valid WorkbenchDTO.SignDTO dto) {
        return Result.ok(workbenchService.sign(id, dto));
    }

    @Operation(summary = "停止运行")
    @PostMapping("/run/{id}/stop")
    public Result<Void> stop(@PathVariable Long id) {
        workbenchService.stop(id);
        return Result.ok();
    }

    @Operation(summary = "评论分页")
    @PostMapping("/comment/page")
    public Result<Page<GenReviewComment>> commentPage(@RequestBody @Valid WorkbenchDTO.CommentPageDTO dto) {
        return Result.ok(workbenchService.commentPage(dto));
    }

    @Operation(summary = "发表评论")
    @PostMapping("/comment")
    public Result<String> addComment(@RequestBody @Valid WorkbenchDTO.CommentDTO dto) {
        return Result.ok(String.valueOf(workbenchService.addComment(dto)));
    }

    @Operation(summary = "回发 Agent")
    @PostMapping("/comment/{id}/send")
    public Result<SendBackVO> sendBack(@PathVariable Long id) {
        return Result.ok(workbenchService.sendBack(id));
    }

    @Operation(summary = "标记评论已解决")
    @PostMapping("/comment/{id}/resolve")
    public Result<Void> resolveComment(@PathVariable Long id) {
        workbenchService.resolveComment(id);
        return Result.ok();
    }

    @Operation(summary = "团队成员列表")
    @GetMapping("/team")
    public Result<List<GenTeamMember>> members() {
        return Result.ok(workbenchService.members());
    }

    @Operation(summary = "Dashboard 汇总")
    @GetMapping("/dashboard")
    public Result<DashboardVO> dashboard(@RequestParam(required = false) Long projectId) {
        return Result.ok(workbenchService.dashboard(projectId));
    }

    @Operation(summary = "授权信息")
    @GetMapping("/license")
    public Result<GenLicense> license() {
        return Result.ok(workbenchService.license());
    }

    @Operation(summary = "更新授权")
    @PutMapping("/license/{id}")
    public Result<Void> updateLicense(@PathVariable Long id, @RequestBody WorkbenchDTO.LicenseDTO dto) {
        workbenchService.updateLicense(id, dto);
        return Result.ok();
    }

    @Operation(summary = "V9.37 验收报告导出（ZIP）")
    @GetMapping("/export/{runId}")
    public ResponseEntity<Resource> exportReport(@PathVariable Long runId) {
        Resource resource = workbenchService.exportReport(runId);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + resource.getFilename() + "\"")
                .body(resource);
    }
}
