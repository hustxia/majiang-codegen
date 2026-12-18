package com.codegen.dto;

import lombok.Data;

/** V10.1 技能包分页查询条件。 */
@Data
public class GenSkillPackPageDTO {

    private Integer pageNum = 1;

    private Integer pageSize = 10;

    /** 关键词：匹配 code / name / description */
    private String keyword;

    private String category;

    private String status;
}
