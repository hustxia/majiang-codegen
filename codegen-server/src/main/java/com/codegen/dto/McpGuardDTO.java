package com.codegen.dto;

import lombok.Data;

import java.util.Map;

/**
 * V10.2 MCP 调用守卫判定入参。
 */
@Data
public class McpGuardDTO {

    /** 工具名 */
    private String toolName;

    /** 调用入参，用于识别高危类型 */
    private Map<String, Object> arguments;
}
