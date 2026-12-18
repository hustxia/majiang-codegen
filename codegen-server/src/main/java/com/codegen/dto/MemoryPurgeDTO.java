package com.codegen.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/** V10.6 记忆清理入参：itemIds / layer / keyword 三选一；reason 必填。 */
@Data
public class MemoryPurgeDTO {

    @NotNull(message = "项目不能为空")
    private Long projectId;

    private List<Long> itemIds;
    private String layer;
    private String keyword;

    @NotBlank(message = "删除原因必填")
    private String reason;

    /** 清理后验证召回用的查询；缺省用被删标题拼装 */
    private String verifyQuery;
}
