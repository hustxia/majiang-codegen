package com.codegen.dto;

import lombok.Data;

/** V10.6 记忆审计日志分页查询入参。 */
@Data
public class MemoryAuditPageDTO {

    private Long projectId;
    private String action;
    private String result;
    private String sourceType;
    private Integer pageNum;
    private Integer pageSize;
}
