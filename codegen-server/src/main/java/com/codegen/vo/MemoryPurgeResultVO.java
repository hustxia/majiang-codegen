package com.codegen.vo;

import lombok.Data;

import java.util.List;

/** V10.6 清理与清空验证结果。 */
@Data
public class MemoryPurgeResultVO {

    /** 清理记录 ID（无目标不产生记录时为空） */
    private Long purgeId;
    private Long projectId;
    private String scope;
    private String scopeValue;
    private String reason;
    /** 清理前命中条数 */
    private Integer targetCount;
    /** 实际物理删除条数 */
    private Integer purgedCount;
    /** 清理后按 ID 回查仍存在条数（应为 0） */
    private Integer remainingCount;
    /** 清理后按 verifyQuery 召回的命中数（针对被删 ID，应为 0） */
    private Integer recallHits;
    /** 仍能被召回的泄漏 ID（应为空） */
    private List<String> leakedIds;
    private String verifyQuery;
    /** CLEARED / LEAKED */
    private String verdict;
    private Integer costMs;
}
