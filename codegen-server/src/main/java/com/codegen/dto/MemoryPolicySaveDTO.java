package com.codegen.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/** V10.6 记忆白名单策略保存入参（projectId 缺省=0 全局）。 */
@Data
public class MemoryPolicySaveDTO {

    /** 0 或缺省=全局默认；>0=项目级覆盖 */
    private Long projectId;

    @NotBlank(message = "来源类型不能为空")
    private String sourceType;

    @NotNull(message = "allowed 不能为空")
    private Boolean allowed;

    private String scopeDesc;

    private String reason;
}
