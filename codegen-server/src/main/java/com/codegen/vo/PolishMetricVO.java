package com.codegen.vo;

import lombok.Data;

import java.math.BigDecimal;

/** 后处理命中度 VO（V4.30 M2.3）；分母=0 时 rate=null 前端显示 "—" */
@Data
public class PolishMetricVO {
    private BigDecimal enumRate;
    private BigDecimal refRate;
    private Integer enumTotal;
    private Integer enumHit;
    private Integer refTotal;
    private Integer refHit;
    private String snapshotTime;
}
