package com.codegen.controller;

import com.codegen.common.result.Result;
import com.codegen.dto.SpecGateSaveDTO;
import com.codegen.entity.GenSpecGate;
import com.codegen.service.SpecGateService;
import com.codegen.vo.SpecGateStatusVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** V10.3 Spec-First 工作台：工件放行看板 + 人为卡点。 */
@Tag(name = "Spec-First 工作台", description = "V10.3：工件状态看板 + 必需工件未确认不放行")
@RestController
@RequestMapping("/gen/spec/gate")
public class SpecGateController {

    @Autowired
    private SpecGateService specGateService;

    @Operation(summary = "工件放行状态看板")
    @GetMapping("/status")
    public Result<SpecGateStatusVO> status(@RequestParam Long projectId) {
        return Result.ok(specGateService.status(projectId));
    }

    @Operation(summary = "流水线 model 步骤前 check 判定")
    @GetMapping("/check")
    public Result<SpecGateStatusVO> check(@RequestParam Long projectId) {
        return Result.ok(specGateService.check(projectId));
    }

    @Operation(summary = "保存/覆盖项目卡点配置（幂等）")
    @PostMapping("/config/save")
    public Result<GenSpecGate> saveConfig(@RequestBody SpecGateSaveDTO dto) {
        return Result.ok(specGateService.saveConfig(dto));
    }

    @Operation(summary = "查询项目卡点配置")
    @GetMapping("/config")
    public Result<GenSpecGate> config(@RequestParam Long projectId) {
        return Result.ok(specGateService.config(projectId));
    }
}
