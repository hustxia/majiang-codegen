package com.codegen.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.codegen.common.result.Result;
import com.codegen.dto.ContextCompactDTO;
import com.codegen.dto.ContextInjectDTO;
import com.codegen.dto.ContextLogPageDTO;
import com.codegen.dto.SpecSnippetSaveDTO;
import com.codegen.entity.GenContextCompressLog;
import com.codegen.entity.GenSpecSnippet;
import com.codegen.service.ContextEngineeringService;
import com.codegen.vo.ContextCompactVO;
import com.codegen.vo.ContextInjectVO;
import com.codegen.vo.ContextSummaryVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** V10.7 上下文工程接口：token 瘦身 + 规范热注入 + 评测台账 */
@Tag(name = "上下文工程", description = "V10.7：上下文压缩 + 规范热注入 + 契约校验")
@RestController
@RequestMapping("/gen/context")
public class ContextEngineeringController {

    @Autowired
    private ContextEngineeringService service;

    @Operation(summary = "规范片段列表（按场景，含 GENERAL）")
    @GetMapping("/snippets")
    public Result<List<GenSpecSnippet>> snippets(@RequestParam(value = "scene", required = false) String scene) {
        return Result.ok(service.snippets(scene));
    }

    @Operation(summary = "保存规范片段")
    @PostMapping("/snippets/save")
    public Result<GenSpecSnippet> saveSnippet(@RequestBody @Valid SpecSnippetSaveDTO dto) {
        return Result.ok(service.saveSnippet(dto));
    }

    @Operation(summary = "上下文压缩预览（不落库；save=true 时落评测记录）")
    @PostMapping("/compact")
    public Result<ContextCompactVO> compact(@RequestBody @Valid ContextCompactDTO dto) {
        return Result.ok(service.compact(dto));
    }

    @Operation(summary = "规范热注入")
    @PostMapping("/inject")
    public Result<ContextInjectVO> inject(@RequestBody ContextInjectDTO dto) {
        return Result.ok(service.inject(dto));
    }

    @Operation(summary = "评测记录分页")
    @PostMapping("/logs/page")
    public Result<Page<GenContextCompressLog>> logsPage(@RequestBody ContextLogPageDTO dto) {
        return Result.ok(service.logsPage(dto));
    }

    @Operation(summary = "上下文工程总览")
    @GetMapping("/summary")
    public Result<ContextSummaryVO> summary() {
        return Result.ok(service.summary());
    }
}
