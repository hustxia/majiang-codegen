package com.codegen.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/** 后处理规则保存（V4.30 M2.3 补齐） */
@Data
public class PolishRuleSaveDTO {

    /** 为空表示新增，否则为更新 */
    private Long id;

    @NotNull(message = "projectId 不能为空")
    private Long projectId;

    @NotBlank(message = "ruleName 不能为空")
    private String ruleName;

    /** DICT / REF */
    @NotBlank(message = "ruleType 不能为空")
    private String ruleType;

    /** COLUMN_NAME / COLUMN_COMMENT / COLUMN_TYPE */
    @NotBlank(message = "matchField 不能为空")
    private String matchField;

    /** 正则表达式（Java Pattern 语法） */
    @NotBlank(message = "matchPattern 不能为空")
    private String matchPattern;

    /** DICT 需含 dictCode；REF 需含 refTable */
    @NotBlank(message = "targetConfig 不能为空")
    private String targetConfig;

    private Integer priority;

    /** 1 启用 / 0 停用，默认启用 */
    private Integer enabled;
}
