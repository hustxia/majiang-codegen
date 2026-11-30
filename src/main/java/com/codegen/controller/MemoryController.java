package com.codegen.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.codegen.common.result.Result;
import com.codegen.dto.*;
import com.codegen.service.MemoryService;
import com.codegen.vo.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

/**
 * V7.30 M3.1 跨会话生成记忆（V9.32）。
 *
 * <p>路径族 /gen/memory，无 /api 前缀（无网关）。Long 主键以字符串下发。
 */
@Tag(name = "项目记忆", description = "三层记忆 + 自动捕获 + 向量召回")
@RestController
@RequestMapping("/gen/memory")
public class MemoryController {

    @Autowired
    private MemoryService memoryService;

    @Operation(summary = "记忆分页")
    @PostMapping("/page")
    public Result<Page<MemoryItemVO>> page(@RequestBody @Valid MemoryPageDTO dto) {
        return Result.ok(memoryService.page(dto));
    }

    @Operation(summary = "看板概览")
    @GetMapping("/overview")
    public Result<MemoryOverviewVO> overview(@RequestParam(value = "projectId", required = false) Long projectId) {
        return Result.ok(memoryService.overview(projectId));
    }

    @Operation(summary = "记忆详情")
    @GetMapping("/{id}")
    public Result<MemoryItemVO> detail(@PathVariable("id") Long id) {
        return Result.ok(memoryService.detail(id));
    }

    @Operation(summary = "新增记忆")
    @PostMapping
    public Result<String> create(@RequestBody @Valid MemoryItemDTO dto) {
        return Result.ok(String.valueOf(memoryService.create(dto)));
    }

    @Operation(summary = "修改记忆")
    @PutMapping("/{id}")
    public Result<String> update(@PathVariable("id") Long id, @RequestBody @Valid MemoryItemDTO dto) {
        return Result.ok(String.valueOf(memoryService.update(id, dto)));
    }

    @Operation(summary = "启停记忆")
    @PostMapping("/{id}/toggle")
    public Result<String> toggle(@PathVariable("id") Long id, @RequestBody @Valid MemoryToggleDTO dto) {
        return Result.ok(String.valueOf(memoryService.toggle(id, dto)));
    }

    @Operation(summary = "软删记忆")
    @DeleteMapping("/{id}")
    public Result<Boolean> delete(@PathVariable("id") Long id) {
        return Result.ok(memoryService.delete(id));
    }

    @Operation(summary = "捕获项目知识（幂等）")
    @PostMapping("/capture")
    public Result<MemoryCaptureVO> capture(@RequestBody @Valid MemoryCaptureDTO dto) {
        return Result.ok(memoryService.capture(dto));
    }

    @Operation(summary = "向量召回 + 注入文本")
    @PostMapping("/recall")
    public Result<MemoryRecallVO> recall(@RequestBody @Valid MemoryRecallDTO dto) {
        return Result.ok(memoryService.recall(dto));
    }

    @Operation(summary = "召回日志分页")
    @PostMapping("/recall-log/page")
    public Result<Page<MemoryRecallLogVO>> recallLogPage(@RequestBody @Valid MemoryRecallLogPageDTO dto) {
        return Result.ok(memoryService.recallLogPage(dto));
    }
}
