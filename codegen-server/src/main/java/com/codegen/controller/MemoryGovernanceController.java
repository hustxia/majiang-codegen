package com.codegen.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.codegen.common.result.Result;
import com.codegen.dto.MemoryAuditPageDTO;
import com.codegen.dto.MemoryPolicySaveDTO;
import com.codegen.dto.MemoryPurgeDTO;
import com.codegen.dto.MemoryVerifyDTO;
import com.codegen.service.MemoryGovernanceService;
import com.codegen.vo.MemoryAuditVO;
import com.codegen.vo.MemoryGovernanceSummaryVO;
import com.codegen.vo.MemoryPolicyVO;
import com.codegen.vo.MemoryPurgeResultVO;
import com.codegen.vo.MemoryWhitelistCheckVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * V10.6 可治理记忆层接口：写入白名单 / 凭据拦截 / 可验证清理 / 审计台账 / 治理总览。
 */
@Tag(name = "记忆治理", description = "V10.6：写入白名单（fail-closed）+ 可验证清理 + 审计")
@RestController
@RequestMapping("/gen/memory/governance")
public class MemoryGovernanceController {

    @Autowired
    private MemoryGovernanceService governanceService;

    @Operation(summary = "有效白名单策略（全局 + 项目覆盖合并）")
    @GetMapping("/policies")
    public Result<List<MemoryPolicyVO>> policies(@RequestParam(value = "projectId", required = false) Long projectId) {
        return Result.ok(governanceService.policies(projectId));
    }

    @Operation(summary = "保存白名单策略（projectId 缺省=0 全局；>0 项目级覆盖）")
    @PostMapping("/policies")
    public Result<MemoryPolicyVO> savePolicy(@RequestBody @Valid MemoryPolicySaveDTO dto) {
        return Result.ok(governanceService.savePolicy(dto));
    }

    @Operation(summary = "清除项目级白名单覆盖（恢复全局判定）")
    @DeleteMapping("/policies")
    public Result<MemoryPolicyVO> resetPolicy(@RequestParam("projectId") Long projectId,
                                              @RequestParam("sourceType") String sourceType) {
        return Result.ok(governanceService.resetPolicy(projectId, sourceType));
    }

    @Operation(summary = "白名单判定")
    @GetMapping("/whitelist/check")
    public Result<MemoryWhitelistCheckVO> check(@RequestParam(value = "projectId", required = false) Long projectId,
                                                @RequestParam("sourceType") String sourceType) {
        return Result.ok(governanceService.check(projectId, sourceType));
    }

    @Operation(summary = "审计日志分页")
    @PostMapping("/audit/page")
    public Result<Page<MemoryAuditVO>> auditPage(@RequestBody(required = false) MemoryAuditPageDTO dto) {
        return Result.ok(governanceService.auditPage(dto == null ? new MemoryAuditPageDTO() : dto));
    }

    @Operation(summary = "治理总览")
    @GetMapping("/summary")
    public Result<MemoryGovernanceSummaryVO> summary(@RequestParam(value = "projectId", required = false) Long projectId) {
        return Result.ok(governanceService.summary(projectId));
    }

    @Operation(summary = "清理并验证：按 itemIds/layer/keyword 物理删除后回查 + 召回复查")
    @PostMapping("/purge")
    public Result<MemoryPurgeResultVO> purge(@RequestBody @Valid MemoryPurgeDTO dto) {
        return Result.ok(governanceService.purge(dto));
    }

    @Operation(summary = "清空复查：按 ID 回查 + 召回复查")
    @PostMapping("/verify")
    public Result<MemoryPurgeResultVO> verify(@RequestBody @Valid MemoryVerifyDTO dto) {
        return Result.ok(governanceService.verify(dto));
    }
}
