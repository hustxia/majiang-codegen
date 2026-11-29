package com.codegen.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.codegen.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * 后处理候选：自动识别出的 dictType / refTable 候选（V4.30 M2.3）。
 *
 * <p>候选由列名后缀、字段注释、字典表三重推断得出；置信度 &lt; 0.8 标"需确认"。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gen_polish_candidate")
public class GenPolishCandidate extends BaseEntity {

    public static final String KIND_ENUM = "ENUM";
    public static final String KIND_REF = "REF";

    public static final String STATUS_PENDING = "PENDING";
    public static final String STATUS_APPLIED = "APPLIED";
    public static final String STATUS_SKIPPED = "SKIPPED";
    public static final String STATUS_REJECTED = "REJECTED";

    private Long projectId;
    private Long columnId;
    private String tableName;
    private String columnName;
    private String targetKind;
    private String candidate;
    private BigDecimal confidence;
    private String source;
    private String status;
    private String reason;
}
