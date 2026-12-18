package com.codegen.dto;

import lombok.Data;

/**
 * V10.2 MCP 工具策略 upsert 入参。
 */
@Data
public class McpPolicySaveDTO {

    private String toolName;

    private String displayName;

    private String riskLevel;

    private Integer whitelistEnabled;

    private Integer needConfirm;

    private String dangerTypes;

    private String remark;
}
