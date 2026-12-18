package com.codegen.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.codegen.dto.McpConfirmPageDTO;
import com.codegen.dto.McpGuardDTO;
import com.codegen.dto.McpPolicySaveDTO;
import com.codegen.entity.GenMcpConfirm;
import com.codegen.entity.GenMcpToolPolicy;
import com.codegen.vo.McpGuardResultVO;

import java.util.List;
import java.util.Map;

/** V10.2 MCP 权限治理服务。 */
public interface GenMcpGovernanceService {

    List<GenMcpToolPolicy> policies();

    /** 按 toolName 幂等 upsert 策略。 */
    GenMcpToolPolicy savePolicy(McpPolicySaveDTO dto);

    /** 调用守卫：allow / need_confirm / deny（fail-closed）。 */
    McpGuardResultVO guard(McpGuardDTO dto);

    Page<GenMcpConfirm> confirmPage(McpConfirmPageDTO dto);

    /** 批准/驳回；重复确认幂等返回当前状态。 */
    GenMcpConfirm decide(Long id, String decision, String operator);
}
