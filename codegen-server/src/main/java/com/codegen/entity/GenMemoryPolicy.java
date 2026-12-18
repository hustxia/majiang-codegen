package com.codegen.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.codegen.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 记忆写入白名单策略（V10.6）。
 *
 * <p>project_id = 0 为全局默认；&gt;0 为项目级覆盖。无策略行 = 默认拒绝（fail-closed）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gen_memory_policy")
public class GenMemoryPolicy extends BaseEntity {

    public static final long GLOBAL_PROJECT = 0L;

    private Long projectId;
    private String sourceType;
    private Integer allowed;
    private String scopeDesc;
    private String reason;
}
