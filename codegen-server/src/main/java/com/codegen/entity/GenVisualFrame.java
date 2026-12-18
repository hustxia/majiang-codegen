package com.codegen.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.codegen.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 视觉交付关键帧（V10.9） */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gen_visual_frame")
public class GenVisualFrame extends BaseEntity {

    private Long deliveryId;
    private Integer frameNo;
    private String page;
    private String description;
    private String frameDigest;
    private String baselineDigest;
    /** 1 与基线不同 / 0 一致 */
    private Integer diff;
}
