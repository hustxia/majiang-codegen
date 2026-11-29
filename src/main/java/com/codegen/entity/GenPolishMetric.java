package com.codegen.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.codegen.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 后处理命中度快照（V4.30 M2.3）。
 *
 * <p>枚举基线 85%、关联基线 75%；分母为 0 时 rate 记 0，VO 转 null 显示 "—"。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gen_polish_metric")
public class GenPolishMetric extends BaseEntity {

    private Long projectId;
    private Integer enumTotal;
    private Integer enumHit;
    private Integer refTotal;
    private Integer refHit;
    private BigDecimal enumRate;
    private BigDecimal refRate;
    private LocalDateTime snapshotTime;
}
