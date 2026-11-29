package com.codegen.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.math.BigDecimal;

/** 后处理候选 VO（V4.30 M2.3）；Long 主键走字符串下发 */
@Data
public class PolishCandidateVO {
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long projectId;
    @JsonSerialize(using = ToStringSerializer.class)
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
