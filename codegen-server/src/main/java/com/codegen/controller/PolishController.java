package com.codegen.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.codegen.common.result.Result;
import com.codegen.dto.PolishApplyDTO;
import com.codegen.dto.PolishCorrectDTO;
import com.codegen.dto.PolishPageDTO;
import com.codegen.dto.PolishRuleSaveDTO;
import com.codegen.dto.PolishScanDTO;
import com.codegen.service.PolishRuleService;
import com.codegen.service.PolishService;
import com.codegen.vo.PolishApplyVO;
import com.codegen.vo.PolishCandidateVO;
import com.codegen.vo.PolishDashboardVO;
import com.codegen.vo.PolishMetricVO;
import com.codegen.vo.PolishRuleVO;
import com.codegen.vo.PolishScanVO;
import com.codegen.vo.PolishSyncLogVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * V9.28 枚举与关联后处理引擎（V4.30 M2.3）。
 *
 * <p>路径族与 {@code /gen/guardrail} 一致，无 {@code /api} 前缀（无网关）。
 */
@Tag(name = "枚举与关联后处理", description = "M2.3：候选识别 + 三处同步 + 命中度")
@RestController
@RequestMapping("/gen/polish")
public class PolishController {

    @Autowired
    private PolishService polishService;

    @Autowired
    private PolishRuleService polishRuleService;

    @Operation(summary = "候选分页")
    @PostMapping("/candidate/page")
    public Result<Page<PolishCandidateVO>> candidatePage(@RequestBody @Valid PolishPageDTO dto) {
        return Result.ok(polishService.candidatePage(dto));
    }

    @Operation(summary = "扫描候选（ENUM 复用 DictDetectService + REF 新增）")
    @PostMapping("/candidate/scan")
    public Result<PolishScanVO> scan(@RequestBody @Valid PolishScanDTO dto) {
        return Result.ok(polishService.scan(dto.getProjectId()));
    }

    @Operation(summary = "应用同步（dryRun 默认 true）")
    @PostMapping("/apply")
    public Result<PolishApplyVO> apply(@RequestBody @Valid PolishApplyDTO dto) {
        return Result.ok(polishService.apply(dto));
    }

    @Operation(summary = "手动纠正候选目标")
    @PutMapping("/candidate/correct")
    public Result<Void> correct(@RequestBody @Valid PolishCorrectDTO dto) {
        polishService.correct(dto);
        return Result.ok();
    }

    @Operation(summary = "命中度统计")
    @GetMapping("/metric")
    public Result<PolishMetricVO> metric(@RequestParam("projectId") Long projectId) {
        return Result.ok(polishService.metric(projectId));
    }

    @Operation(summary = "同步留痕分页")
    @PostMapping("/sync-log/page")
    public Result<Page<PolishSyncLogVO>> syncLogPage(@RequestBody @Valid PolishPageDTO dto) {
        return Result.ok(polishService.syncLogPage(dto));
    }

    @Operation(summary = "阈值（前端标红用）")
    @GetMapping("/thresholds")
    public Result<Map<String, Object>> thresholds() {
        return Result.ok(Map.of(
                "enum", com.codegen.service.impl.PolishServiceImpl.thresholdEnum(),
                "ref", com.codegen.service.impl.PolishServiceImpl.thresholdRef()));
    }

    @Operation(summary = "质量看板：枚举/关联总数、命中、命中率、误判、待人工")
    @GetMapping("/dashboard")
    public Result<PolishDashboardVO> dashboard(@RequestParam("projectId") Long projectId) {
        return Result.ok(polishService.dashboard(projectId));
    }

    @Operation(summary = "转人工：保持待处理，不写字段元数据")
    @PostMapping("/items/{id}/manual")
    public Result<Void> manual(@PathVariable("id") Long id) {
        polishService.markManual(id);
        return Result.ok();
    }

    @Operation(summary = "标记误判：仅未应用项可标记")
    @PostMapping("/items/{id}/false-positive")
    public Result<Void> falsePositive(@PathVariable("id") Long id) {
        polishService.markFalsePositive(id);
        return Result.ok();
    }

    @Operation(summary = "规则列表")
    @GetMapping("/rules")
    public Result<List<PolishRuleVO>> rules(@RequestParam("projectId") Long projectId) {
        return Result.ok(polishRuleService.list(projectId));
    }

    @Operation(summary = "规则新增/修改")
    @PostMapping("/rule/save")
    public Result<PolishRuleVO> saveRule(@RequestBody @Valid PolishRuleSaveDTO dto) {
        return Result.ok(polishRuleService.save(dto));
    }

    @Operation(summary = "规则启用/停用")
    @PostMapping("/rule/{id}/toggle")
    public Result<Void> toggleRule(@PathVariable("id") Long id) {
        polishRuleService.toggle(id);
        return Result.ok();
    }
}
