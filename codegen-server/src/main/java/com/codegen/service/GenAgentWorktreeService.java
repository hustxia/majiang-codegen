package com.codegen.service;

import com.codegen.dto.AgentRunStartDTO;
import com.codegen.vo.AgentPlanVO;
import com.codegen.vo.AgentRunVO;
import com.codegen.vo.AgentSummaryVO;
import com.codegen.vo.AgentZeroDiffVO;

import java.util.List;

/**
 * V10.5 隔离式多 Agent 编排服务：4 Writer 各自独立 worktree + 主流程单点收口 + 开关 OFF 零 diff 验证。
 */
public interface GenAgentWorktreeService {

    /** 编排计划：4 个 Writer 的文件域与域重叠自检（重叠数恒 0） */
    AgentPlanVO plan();

    /** 启动一次运行：ISOLATED → 各写 worktree 后停在 ISOLATED_READY；SHARED → 直写后 SHARED_DONE */
    AgentRunVO start(AgentRunStartDTO dto);

    /** 单点收口：仅隔离模式待收口运行可调用；重复/非隔离 400 */
    AgentRunVO merge(Long runId);

    /** 零 diff 验证：同参数 SHARED 与 ISOLATED+merge 各产一棵树，逐字节对比 */
    AgentZeroDiffVO zeroDiff(AgentRunStartDTO dto);

    /** 最近运行列表（不带 worktrees） */
    List<AgentRunVO> runs(int limit);

    /** 运行详情（带 4 个 worktree 台账） */
    AgentRunVO detail(Long runId);

    /** 编排总览统计 */
    AgentSummaryVO summary();
}
