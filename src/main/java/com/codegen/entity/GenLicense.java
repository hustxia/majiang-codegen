package com.codegen.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.codegen.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;

/** 工作台企业授权 License（V9.35） */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gen_license")
public class GenLicense extends BaseEntity {

    public static final String PLAN_ENTERPRISE = "ENTERPRISE";
    public static final String PLAN_TRIAL = "TRIAL";

    public static final String L_ACTIVE = "ACTIVE";
    public static final String L_EXPIRED = "EXPIRED";
    public static final String L_REVOKED = "REVOKED";

    private String licenseKey;
    private String plan;
    private String holder;
    private Integer seatsTotal;
    private Integer seatsUsed;
    private LocalDate issuedAt;
    private LocalDate expiresAt;
    private String status;
    private String features;
}
