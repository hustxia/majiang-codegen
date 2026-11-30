package com.codegen.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

/** 后处理规则 VO（V4.30 M2.3 补齐）；Long 主键走字符串下发 */
@Data
public class PolishRuleVO {
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long projectId;
    private String ruleName;
    private String ruleType;
    private String matchField;
    private String matchPattern;
    private String targetConfig;
    private Integer priority;
    private Integer enabled;
}
