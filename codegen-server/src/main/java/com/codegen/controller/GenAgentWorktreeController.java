package com.codegen.controller;

import com.codegen.common.result.Result;
import com.codegen.dto.AgentRunStartDTO;
import com.codegen.service.GenAgentWorktreeService;
import com.codegen.vo.AgentPlanVO;
import com.codegen.vo.AgentRunVO;
import com.codegen.vo.AgentSummaryVO;
import com.codegen.vo.AgentZeroDiffVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * V10.5 隔离式多 Agent 编排接口：编排计划 / 隔离运行 / 单点收口 / 零 diff 验证 / 台账。
 */
@Tag(name = "多 Agent 编排", description = "V10.5：4 Writer 各自独立 worktree + 主流程单点收口 + 开关 OFF 零 diff")
@RestController
@RequestMapping("/gen/agent")
public class GenAgentWorktreeController {

    @Autowired
    private GenAgentWorktreeService agentService;

    @Operation(summary = "编排计划：4 个 Writer 的文件域与域重叠自检（重叠数恒 0）")
    @GetMapping("/plan")
    public Result<AgentPlanVO> plan() {
        return Result.ok(agentService.plan());
    }

    @Operation(summary = "启动运行：ISOLATED 各写 worktree 后待收口；SHARED 开关 OFF 直写")
    @PostMapping("/run")
    public Result<AgentRunVO> start(@RequestBody(required = false) AgentRunStartDTO dto) {
        return Result.ok(agentService.start(dto));
    }

    @Operation(summary = "单点收口：仅隔离模式待收口运行可调用")
    @PostMapping("/run/{id}/merge")
    public Result<AgentRunVO> merge(@PathVariable("id") Long id) {
        return Result.ok(agentService.merge(id));
    }

    @Operation(summary = "零 diff 验证：同参数 SHARED vs ISOLATED+merge 逐字节对比")
    @PostMapping("/zero-diff")
    public Result<AgentZeroDiffVO> zeroDiff(@RequestBody(required = false) AgentRunStartDTO dto) {
        return Result.ok(agentService.zeroDiff(dto));
    }

    @Operation(summary = "最近运行列表")
    @GetMapping("/runs")
    public Result<List<AgentRunVO>> runs(@RequestParam(value = "limit", defaultValue = "20") int limit) {
        return Result.ok(agentService.runs(limit));
    }

    @Operation(summary = "运行详情（含 4 个 worktree 台账）")
    @GetMapping("/run/{id}")
    public Result<AgentRunVO> detail(@PathVariable("id") Long id) {
        return Result.ok(agentService.detail(id));
    }

    @Operation(summary = "编排总览统计")
    @GetMapping("/summary")
    public Result<AgentSummaryVO> summary() {
        return Result.ok(agentService.summary());
    }
}
