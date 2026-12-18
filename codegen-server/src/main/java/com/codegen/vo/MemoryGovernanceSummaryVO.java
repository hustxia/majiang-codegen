package com.codegen.vo;

import lombok.Data;

/** V10.6 记忆治理总览。 */
@Data
public class MemoryGovernanceSummaryVO {

    private Integer policyTotal = 0;
    private Integer allowedTotal = 0;
    private Integer deniedTotal = 0;

    private Long auditTotal = 0L;
    private Long denyCount = 0L;
    private Long writeCount = 0L;
    private Long readCount = 0L;
    private Long purgeCount = 0L;
    private Long clearedCount = 0L;
    private Long leakedCount = 0L;

    private String lastPurgeTime = "";
    private String lastVerdict = "";

    /** 当前记忆条目数（按项目过滤） */
    private Long itemTotal = 0L;
    /** 召回日志总数（按项目过滤） */
    private Long recallLogTotal = 0L;
}
