package com.codegen.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.codegen.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 工作台团队成员（V9.35） */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gen_team_member")
public class GenTeamMember extends BaseEntity {

    public static final String R_OWNER = "OWNER";
    public static final String R_REVIEWER = "REVIEWER";
    public static final String R_DEV = "DEV";

    private String memberName;
    private String roleCode;
    private String permSummary;
    private String activityDesc;
    private Integer status;
}
