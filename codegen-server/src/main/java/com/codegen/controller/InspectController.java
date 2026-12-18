package com.codegen.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.codegen.common.result.Result;
import com.codegen.dto.*;
import com.codegen.service.InspectService;
import com.codegen.vo.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

/**
 * V9.29 截图验收与视觉回归（V4.30 M2.4）。
 *
 * <p>路径族与 /gen/polish 一致，无 /api 前缀（无网关）。
 */
@Tag(name = "截图验收与视觉回归", description = "M2.4：巡检任务 + 逐页巡检 + 视觉回归 + 验收签名")
@RestController
@RequestMapping("/gen/inspect")
public class InspectController {

    @Autowired
    private InspectService inspectService;

    @Operation(summary = "任务分页")
    @PostMapping("/task/page")
    public Result<Page<InspectTaskVO>> taskPage(@RequestBody @Valid InspectTaskPageDTO dto) {
        return Result.ok(inspectService.taskPage(dto));
    }

    @Operation(summary = "创建任务")
    @PostMapping("/task")
    public Result<Long> createTask(@RequestBody @Valid InspectTaskCreateDTO dto) {
        return Result.ok(inspectService.createTask(dto));
    }

    @Operation(summary = "任务详情")
    @GetMapping("/task/{id}")
    public Result<InspectTaskVO> task(@PathVariable("id") Long id) {
        return Result.ok(inspectService.task(id));
    }

    @Operation(summary = "开始巡检（dryRun 默认 false）")
    @PostMapping("/task/{id}/run")
    public Result<InspectRunVO> run(@PathVariable("id") Long id, @RequestBody(required = false) InspectRunDTO dto) {
        if (dto == null) dto = new InspectRunDTO();
        dto.setTaskId(id);
        return Result.ok(inspectService.run(dto));
    }

    @Operation(summary = "页面结果分页")
    @PostMapping("/page/page")
    public Result<Page<InspectPageVO>> pagePage(@RequestBody @Valid InspectPagePageDTO dto) {
        return Result.ok(inspectService.pagePage(dto));
    }

    @Operation(summary = "设为视觉基线")
    @PostMapping("/baseline")
    public Result<Long> setBaseline(@RequestBody @Valid InspectBaselineDTO dto) {
        return Result.ok(inspectService.setBaseline(dto));
    }

    @Operation(summary = "验收签名")
    @PostMapping("/signature")
    public Result<Long> sign(@RequestBody @Valid InspectSignatureDTO dto) {
        return Result.ok(inspectService.sign(dto));
    }

    @Operation(summary = "看板概览")
    @GetMapping("/overview")
    public Result<InspectOverviewVO> overview(@RequestParam(value = "projectId", required = false) Long projectId) {
        return Result.ok(inspectService.overview(projectId));
    }
}
