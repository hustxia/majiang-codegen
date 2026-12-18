package com.codegen.vo;

import lombok.Data;

/** V10.1 技能包详情：元数据 + SKILL.md 正文。 */
@Data
public class SkillPackDetailVO {

    private String code;

    private String name;

    private String category;

    private String description;

    private String version;

    private String triggerDesc;

    private String status;

    private String filePath;

    /** SKILL.md 正文（Markdown） */
    private String content;
}
