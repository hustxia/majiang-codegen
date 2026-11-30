package com.codegen.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.codegen.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * 记忆召回日志（V7.30 M3.1 / V9.32）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gen_memory_recall_log")
public class GenMemoryRecallLog extends BaseEntity {

    private Long projectId;
    private String queryText;
    private String layers;
    private Integer topK;
    private BigDecimal minScore;
    private Integer hitCount;
    private BigDecimal topScore;
    private Integer costMs;
    private String hitIds;
}
