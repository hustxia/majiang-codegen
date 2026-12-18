package com.codegen.vo;

import lombok.Data;

import java.math.BigDecimal;

/** 后处理质量看板 VO（V4.30 M2.3 补齐）；全部指标由后端计算，前端直接渲染 */
@Data
public class PolishDashboardVO {
    private Integer enumTotal;
    private Integer enumHit;
    private BigDecimal enumRate;
    private Integer enumFalsePositive;
    private Integer enumPending;
    private Integer refTotal;
    private Integer refHit;
    private BigDecimal refRate;
    private Integer refFalsePositive;
    private Integer refPending;
}
