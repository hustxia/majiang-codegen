package com.codegen.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/** 交付链分页查询（V4.30 W13 / V9.30） */
@Data
public class ReleasePageDTO {

    @NotNull(message = "pageNum 不能为空")
    @Min(value = 1, message = "pageNum 最小 1")
    private Integer pageNum = 1;

    @NotNull(message = "pageSize 不能为空")
    @Min(value = 1, message = "pageSize 最小 1")
    @Max(value = 100, message = "pageSize 最大 100")
    private Integer pageSize = 10;

    /** 按项目过滤（可选） */
    private Long projectId;

    /** 按链状态过滤（可选） */
    private String status;
}
