package com.codegen.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.codegen.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * Agent 技能包元数据（V10.1）；SKILL.md 正文存 classpath:/skills/{code}/SKILL.md。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gen_skill_pack")
public class GenSkillPack extends BaseEntity {

    private String code;

    private String name;

    private String category;

    private String description;

    private String version;

    private String triggerDesc;

    /** ACTIVE / DISABLED */
    private String status;

    /** classpath / user */
    private String source;

    private String filePath;
}
