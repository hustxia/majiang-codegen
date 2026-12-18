package com.codegen.vo;

import lombok.Data;

/** V10.6 白名单判定结果。 */
@Data
public class MemoryWhitelistCheckVO {

    private Long projectId;
    private String sourceType;
    private Boolean allowed;
    private String scope;
    private String scopeDesc;
    private String reason;
}
