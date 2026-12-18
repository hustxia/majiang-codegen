package com.codegen.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import com.codegen.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** SBOM 组件（V10.10） */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gen_sbom_component")
public class GenSbomComponent extends BaseEntity {

    private Long sbomId;
    private String name;
    private String version;
    private String purl;

    /** license 在部分 SQL 方言是关键字，显式加反引号映射 */
    @TableField("`license`")
    private String license;

    private String risk;
}
