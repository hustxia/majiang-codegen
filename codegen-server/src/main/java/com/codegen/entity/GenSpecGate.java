package com.codegen.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.codegen.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * Spec-First 工件卡点配置（V10.3）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gen_spec_gate")
public class GenSpecGate extends BaseEntity {

    private Long projectId;

    /** 必需工件类型逗号分隔 */
    private String requiredTypes;

    /** 1 启用 0 关闭 */
    private Integer gateEnabled;

    private String remark;
}
