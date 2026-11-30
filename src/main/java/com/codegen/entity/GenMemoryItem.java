package com.codegen.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.codegen.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 跨会话生成记忆条目（V7.30 M3.1 / V9.32）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gen_memory_item")
public class GenMemoryItem extends BaseEntity {

    public static final String LAYER_WORKING = "WORKING";
    public static final String LAYER_FACT = "FACT";
    public static final String LAYER_EPISODE = "EPISODE";

    public static final String KIND_CONSTITUTION_SLICE = "CONSTITUTION_SLICE";
    public static final String KIND_GATE_ISSUE = "GATE_ISSUE";
    public static final String KIND_INSPECT_SIGN = "INSPECT_SIGN";
    public static final String KIND_RELEASE_SIGN = "RELEASE_SIGN";
    public static final String KIND_MANUAL = "MANUAL";

    public static final String STATUS_ENABLED = "ENABLED";
    public static final String STATUS_DISABLED = "DISABLED";

    private Long projectId;
    private String layer;
    private String kind;
    private String title;
    private String contentMd;
    private String tags;
    private String sourceType;
    private Long sourceId;
    private String sliceKey;
    private BigDecimal weight;
    private String status;
    private LocalDateTime expireTime;
    private Integer hitCount;
    private LocalDateTime lastHitTime;
}
