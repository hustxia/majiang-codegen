package com.codegen.vo;

import lombok.Data;

import java.time.LocalDateTime;

/** V10.6 审计日志视图。 */
@Data
public class MemoryAuditVO {

    private Long id;
    private Long projectId;
    private String action;
    private String targetType;
    private String targetId;
    private String sourceType;
    private String result;
    private String detail;
    private LocalDateTime createTime;
}
