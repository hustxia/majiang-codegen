package com.codegen.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.codegen.common.result.Result;
import com.codegen.dto.SupplyScanDTO;
import com.codegen.dto.SupplyScanPageDTO;
import com.codegen.dto.SupplyWaiveDTO;
import com.codegen.entity.GenSupplyGate;
import com.codegen.service.SupplyChainService;
import com.codegen.vo.SupplyScanVO;
import com.codegen.vo.SupplySbomVO;
import com.codegen.vo.SupplySummaryVO;
import com.codegen.vo.SupplyWaiveVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** V10.10 供应链安全接口 */
@Tag(name = "供应链安全", description = "V10.10：SBOM + 依赖/密钥门禁 + 误报回填")
@RestController
@RequestMapping("/gen/supply")
public class SupplyChainController {

    @Autowired
    private SupplyChainService service;

    @Operation(summary = "扫描（依赖→SBOM→漏洞/密钥门禁）")
    @PostMapping("/scan")
    public Result<SupplyScanVO> scan(@RequestBody @Valid SupplyScanDTO dto) {
        return Result.ok(service.scan(dto));
    }

    @Operation(summary = "误报申诉回填（重算结论）")
    @PostMapping("/waive")
    public Result<SupplyWaiveVO> waive(@RequestBody @Valid SupplyWaiveDTO dto) {
        return Result.ok(service.waive(dto));
    }

    @Operation(summary = "SBOM 详情 + 组件列表")
    @GetMapping("/sbom/{id}")
    public Result<SupplySbomVO> sbom(@PathVariable("id") Long id) {
        return Result.ok(service.sbom(id));
    }

    @Operation(summary = "扫描台账分页")
    @PostMapping("/scans/page")
    public Result<Page<GenSupplyGate>> scansPage(@RequestBody SupplyScanPageDTO dto) {
        return Result.ok(service.scansPage(dto));
    }

    @Operation(summary = "供应链安全总览")
    @GetMapping("/summary")
    public Result<SupplySummaryVO> summary() {
        return Result.ok(service.summary());
    }
}
