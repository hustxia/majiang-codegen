package com.codegen.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.codegen.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 后处理自定义规则（V4.30 M2.3 补齐）。
 *
 * <p>规则只做「列名/注释/类型 → dictType 或 refTable」的显式映射，
 * 优先级高于内置识别；停用后下一次扫描立即不再生效。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gen_polish_rule")
public class GenPolishRule extends BaseEntity {

    public static final String TYPE_DICT = "DICT";
    public static final String TYPE_REF = "REF";

    public static final String FIELD_COLUMN_NAME = "COLUMN_NAME";
    public static final String FIELD_COLUMN_COMMENT = "COLUMN_COMMENT";
    public static final String FIELD_COLUMN_TYPE = "COLUMN_TYPE";

    private Long projectId;
    private String ruleName;
    private String ruleType;
    private String matchField;
    private String matchPattern;
    private String targetConfig;
    private Integer priority;
    private Integer enabled;
}
