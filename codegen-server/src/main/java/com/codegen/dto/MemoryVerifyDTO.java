package com.codegen.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/** V10.6 清空复查入参：按给定条目 ID 回查 + 召回复查。 */
@Data
public class MemoryVerifyDTO {

    @NotNull(message = "项目不能为空")
    private Long projectId;

    @NotEmpty(message = "itemIds 不能为空")
    private List<Long> itemIds;

    private String query;
}
