package com.codegen.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.codegen.common.result.Result;
import com.codegen.dto.McpConfirmPageDTO;
import com.codegen.dto.McpGuardDTO;
import com.codegen.dto.McpPolicySaveDTO;
import com.codegen.entity.GenMcpConfirm;
import com.codegen.entity.GenMcpToolPolicy;
import com.codegen.service.GenMcpGovernanceService;
import com.codegen.vo.McpGuardResultVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * V10.2 MCP 权限治理接口：工具策略 / 调用守卫 / 高危确认台账。
 */
@Tag(name = "MCP 权限治理", description = "V10.2：工具分级、白名单、4 类高危人工确认闭环")
@RestController
@RequestMapping("/gen/mcp")
public class GenMcpGovernanceController {

    @Autowired
    private GenMcpGovernanceService governanceService;

    @Operation(summary = "工具安全策略列表")
    @GetMapping("/policies")
    public Result<List<GenMcpToolPolicy>> policies() {
        return Result.ok(governanceService.policies());
    }

    @Operation(summary = "保存工具安全策略（幂等 upsert）")
    @PostMapping("/policy/save")
    public Result<GenMcpToolPolicy> savePolicy(@RequestBody McpPolicySaveDTO dto) {
        return Result.ok(governanceService.savePolicy(dto));
    }

    @Operation(summary = "调用守卫判定：allow / need_confirm / deny")
    @PostMapping("/guard")
    public Result<McpGuardResultVO> guard(@RequestBody McpGuardDTO dto) {
        return Result.ok(governanceService.guard(dto));
    }

    @Operation(summary = "高危确认台账分页")
    @PostMapping("/confirm/page")
    public Result<Page<GenMcpConfirm>> confirmPage(@RequestBody McpConfirmPageDTO dto) {
        return Result.ok(governanceService.confirmPage(dto));
    }

    @Operation(summary = "批准确认单")
    @PostMapping("/confirm/{id}/approve")
    public Result<GenMcpConfirm> approve(@PathVariable Long id) {
        return Result.ok(governanceService.decide(id, "APPROVED", "admin"));
    }

    @Operation(summary = "驳回确认单")
    @PostMapping("/confirm/{id}/reject")
    public Result<GenMcpConfirm> reject(@PathVariable Long id) {
        return Result.ok(governanceService.decide(id, "REJECTED", "admin"));
    }
}
