package com.codegen.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.codegen.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 生成工程 SBOM（V10.10） */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gen_sbom")
public class GenSbom extends BaseEntity {

    private Long projectId;
    private String projectName;
    private String format;
    private Integer componentCnt;
    private String digest;
    private Long scanId;
}
