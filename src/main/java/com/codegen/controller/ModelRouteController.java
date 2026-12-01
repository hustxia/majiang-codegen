package com.codegen.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.codegen.common.result.Result;
import com.codegen.dto.ModelRouteDTO;
import com.codegen.entity.GenModelProvider;
import com.codegen.entity.GenModelRouteLog;
import com.codegen.entity.GenModelRoutePolicy;
import com.codegen.service.ModelRouteService;
import com.codegen.vo.ModelRouteVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

/** V7.30 M3.2 本地模型路由与降本（V9.34），路径族 /gen/model-route */
@Tag(name = "模型路由", description = "敏感强制本地 + 离线降级 + 成本核算")
@RestController
@RequestMapping("/gen/model-route")
public class ModelRouteController {

    @Autowired private ModelRouteService modelRouteService;

    @Operation(summary = "Provider 分页")
    @PostMapping("/provider/page")
    public Result<Page<GenModelProvider>> providerPage(@RequestBody @Valid ModelRouteDTO.PageDTO dto) {
        return Result.ok(modelRouteService.providerPage(dto));
    }

    @Operation(summary = "新增 Provider")
    @PostMapping("/provider")
    public Result<String> saveProvider(@RequestBody @Valid ModelRouteDTO.ProviderDTO dto) {
        return Result.ok(String.valueOf(modelRouteService.saveProvider(dto)));
    }

    @Operation(summary = "修改 Provider")
    @PutMapping("/provider/{id}")
    public Result<String> updateProvider(@PathVariable Long id, @RequestBody @Valid ModelRouteDTO.ProviderDTO dto) {
        return Result.ok(String.valueOf(modelRouteService.updateProvider(id, dto)));
    }

    @Operation(summary = "启停 Provider")
    @PostMapping("/provider/{id}/toggle")
    public Result<Void> toggleProvider(@PathVariable Long id, @RequestParam boolean enabled) {
        modelRouteService.toggleProvider(id, enabled);
        return Result.ok();
    }

    @Operation(summary = "探活")
    @PostMapping("/provider/{id}/health")
    public Result<ModelRouteVO.HealthVO> health(@PathVariable Long id) {
        return Result.ok(modelRouteService.healthCheck(id));
    }

    @Operation(summary = "策略分页")
    @PostMapping("/policy/page")
    public Result<Page<GenModelRoutePolicy>> policyPage(@RequestBody ModelRouteDTO.PageDTO dto) {
        return Result.ok(modelRouteService.policyPage(dto));
    }

    @Operation(summary = "保存策略")
    @PostMapping("/policy")
    public Result<String> savePolicy(@RequestBody ModelRouteDTO.PolicyDTO dto) {
        return Result.ok(String.valueOf(modelRouteService.savePolicy(dto)));
    }

    @Operation(summary = "决策试验")
    @PostMapping("/decide")
    public Result<ModelRouteVO.DecisionVO> decide(@RequestBody ModelRouteDTO.DecideDTO dto) {
        return Result.ok(modelRouteService.decide(dto));
    }

    @Operation(summary = "决策日志分页")
    @PostMapping("/log/page")
    public Result<Page<GenModelRouteLog>> logPage(@RequestBody ModelRouteDTO.PageDTO dto) {
        return Result.ok(modelRouteService.logPage(dto));
    }

    @Operation(summary = "看板汇总")
    @GetMapping("/dashboard")
    public Result<ModelRouteVO.DashboardVO> dashboard() {
        return Result.ok(modelRouteService.dashboard());
    }
}
