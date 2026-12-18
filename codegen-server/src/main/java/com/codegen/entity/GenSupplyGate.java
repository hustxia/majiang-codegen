package com.codegen.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.codegen.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 供应链依赖门禁结果（V10.10） */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gen_supply_gate")
public class GenSupplyGate extends BaseEntity {

    public static final String V_PASS = "PASS";
    public static final String V_WARN = "WARN";
    public static final String V_BLOCK = "BLOCK";

    private Long projectId;
    private String projectName;
    private Integer componentCnt;
    private Long sbomId;
    private Integer vulnCritical;
    private Integer vulnHigh;
    private Integer vulnWarn;
    private Integer secretHits;
    private Integer waivedCount;
    private String verdict;
    private String findingsJson;
    private Integer costMs;
}
