package com.codegen.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.codegen.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 视觉回归基线截图（V4.30 M2.4 / V9.29）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gen_inspect_baseline")
public class GenInspectBaseline extends BaseEntity {

    private Long projectId;
    private String pagePath;
    private String screenshot;
    private String imageHash;
    private String setBy;
    private LocalDateTime setTime;
}
