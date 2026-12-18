package com.codegen.vo;

import lombok.Data;

/**
 * V10.2 MCP 守卫判定结果：allow / need_confirm / deny。
 */
@Data
public class McpGuardResultVO {

    /** ALLOW / NEED_CONFIRM / DENY */
    private String decision;

    /** 判定原因 */
    private String reason;

    /** 命中的高危类型 */
    private String dangerType;

    /** 工具分级 */
    private String riskLevel;

    /** need_confirm 时生成的确认单 ID（字符串下发） */
    private String confirmId;

    public static McpGuardResultVO allow(String reason, String riskLevel) {
        McpGuardResultVO v = new McpGuardResultVO();
        v.setDecision("ALLOW");
        v.setReason(reason);
        v.setRiskLevel(riskLevel);
        return v;
    }

    public static McpGuardResultVO deny(String reason) {
        McpGuardResultVO v = new McpGuardResultVO();
        v.setDecision("DENY");
        v.setReason(reason);
        return v;
    }

    public static McpGuardResultVO needConfirm(String reason, String dangerType, String riskLevel, String confirmId) {
        McpGuardResultVO v = new McpGuardResultVO();
        v.setDecision("NEED_CONFIRM");
        v.setReason(reason);
        v.setDangerType(dangerType);
        v.setRiskLevel(riskLevel);
        v.setConfirmId(confirmId);
        return v;
    }
}
