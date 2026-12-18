package com.codegen.dto;

import lombok.Data;

/**
 * V10.2 MCP 确认台账分页查询入参。
 */
@Data
public class McpConfirmPageDTO {

    private Integer pageNum = 1;

    private Integer pageSize = 10;

    private String status;

    private String toolName;
}
