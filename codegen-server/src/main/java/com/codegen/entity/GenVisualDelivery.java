package com.codegen.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.codegen.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 视觉交付记录（V10.9） */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gen_visual_delivery")
public class GenVisualDelivery extends BaseEntity {

    public static final String VERDICT_PASS = "PASS";
    public static final String VERDICT_FAIL = "FAIL";

    private Long projectId;
    private String title;
    private Integer stepCount;
    private String manifestDigest;
    private String signature;
    private Long baselineId;
    private Integer diffFrames;
    private Integer diffThreshold;
    /** 1 可复现 / 0 不可复现 */
    private Integer reproducible;
    private Integer verifyOk;
    private String verdict;
    private Integer costMs;
}
