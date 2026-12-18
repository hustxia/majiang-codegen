package com.codegen.vo;

import lombok.Data;

/** V10.6 记忆白名单有效策略视图（全局与项目覆盖合并后的最终判定）。 */
@Data
public class MemoryPolicyVO {

    /** 来源类型：CONSTITUTION/GATE_REPORT/INSPECT_SIGN/RELEASE_CHAIN/MANUAL */
    private String sourceType;

    /** 最终是否允许（fail-closed，无策略行=false） */
    private Boolean allowed;

    /** PROJECT（项目级覆盖命中）/ GLOBAL（全局命中）/ DEFAULT_DENY（无策略行） */
    private String scope;

    /** 是否存在项目级覆盖行（前排按钮据此切换「恢复全局」/「项目覆盖」） */
    private Boolean override;

    /** 命中策略行 ID（DEFAULT_DENY 时为空） */
    private Long policyId;

    private String scopeDesc;

    private String reason;
}
