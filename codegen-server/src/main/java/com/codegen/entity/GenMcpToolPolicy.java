package com.codegen.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.codegen.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * MCP 工具安全策略（V10.2）：分级 / 白名单 / 高危确认开关。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gen_mcp_tool_policy")
public class GenMcpToolPolicy extends BaseEntity {

    private String toolName;

    private String displayName;

    /** READ / WRITE / DANGEROUS */
    private String riskLevel;

    /** 1 在白名单 0 不在 */
    private Integer whitelistEnabled;

    /** 1 需人工确认 0 否 */
    private Integer needConfirm;

    /** DB_CREATE/DEPLOY/NETWORK/DATA_EXPORT 逗号分隔 */
    private String dangerTypes;

    private String remark;
}
