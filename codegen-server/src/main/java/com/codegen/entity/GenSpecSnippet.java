package com.codegen.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.codegen.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 最新 Web 规范片段库（V10.7 热注入） */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gen_spec_snippet")
public class GenSpecSnippet extends BaseEntity {

    private String snippetKey;
    private String title;
    private String scene;
    private String content;
    private Integer tokenCost;
    private Integer priority;
    private Integer enabled;
    private Integer hitCount;
}
