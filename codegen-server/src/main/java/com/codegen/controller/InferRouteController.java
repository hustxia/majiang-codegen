package com.codegen.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.codegen.common.result.Result;
import com.codegen.dto.InferLogPageDTO;
import com.codegen.dto.InferPolicySaveDTO;
import com.codegen.dto.InferRouteDTO;
import com.codegen.entity.GenInferRouteLog;
import com.codegen.entity.GenInferRoutePolicy;
import com.codegen.service.InferRouteService;
import com.codegen.vo.InferRouteVO;
import com.codegen.vo.InferSummaryVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** V10.8 云边分层推理路由接口 */
@Tag(name = "推理路由", description = "V10.8：敏感走本地 / 复杂走云 / 离线可用 / 决策可观测")
@RestController
@RequestMapping("/gen/infer")
public class InferRouteController {

    @Autowired
    private InferRouteService service;

    @Operation(summary = "路由策略列表")
    @GetMapping("/policies")
    public Result<List<GenInferRoutePolicy>> policies() {
        return Result.ok(service.policies());
    }

    @Operation(summary = "保存路由策略")
    @PostMapping("/policies/save")
    public Result<GenInferRoutePolicy> savePolicy(@RequestBody @Valid InferPolicySaveDTO dto) {
        return Result.ok(service.savePolicy(dto));
    }

    @Operation(summary = "路由决策（落决策日志）")
    @PostMapping("/route")
    public Result<InferRouteVO> route(@RequestBody @Valid InferRouteDTO dto) {
        return Result.ok(service.route(dto));
    }

    @Operation(summary = "决策日志分页")
    @PostMapping("/logs/page")
    public Result<Page<GenInferRouteLog>> logsPage(@RequestBody InferLogPageDTO dto) {
        return Result.ok(service.logsPage(dto));
    }

    @Operation(summary = "推理路由总览")
    @GetMapping("/summary")
    public Result<InferSummaryVO> summary() {
        return Result.ok(service.summary());
    }
}
