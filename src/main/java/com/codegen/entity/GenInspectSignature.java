package com.codegen.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.codegen.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 验收签名留痕（V4.30 M2.4 / V9.29）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gen_inspect_signature")
public class GenInspectSignature extends BaseEntity {

    public static final String CONCLUSION_PASS = "PASS";
    public static final String CONCLUSION_REJECT = "REJECT";

    private Long taskId;
    private String conclusion;
    private String opinion;
    private String signBy;
    private LocalDateTime signTime;
}
