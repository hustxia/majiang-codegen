package com.codegen.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.codegen.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * MCP 高危动作人工确认台账（V10.2）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gen_mcp_confirm")
public class GenMcpConfirm extends BaseEntity {

    private String toolName;

    private String riskLevel;

    /** 命中的高危类型 */
    private String dangerType;

    /** 调用入参 JSON 快照 */
    private String argumentsJson;

    private String reason;

    /** REQUESTED / APPROVED / REJECTED */
    private String status;

    private String requestedBy;

    private String confirmedBy;

    private LocalDateTime confirmTime;
}
