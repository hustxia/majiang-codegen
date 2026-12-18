package com.codegen.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.codegen.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 记忆清理与清空验证记录（V10.6）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gen_memory_purge_record")
public class GenMemoryPurgeRecord extends BaseEntity {

    public static final String SCOPE_IDS = "IDS";
    public static final String SCOPE_LAYER = "LAYER";
    public static final String SCOPE_KEYWORD = "KEYWORD";

    public static final String VERDICT_CLEARED = "CLEARED";
    public static final String VERDICT_LEAKED = "LEAKED";

    private Long projectId;
    private String scope;
    private String scopeValue;
    private String reason;
    private Integer purgedCount;
    private Integer targetCount;
    private Integer remainingCount;
    private Integer recallHits;
    private String leakedIds;
    private String verifyQuery;
    private String verdict;
    private Integer costMs;
}
