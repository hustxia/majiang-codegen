package com.codegen.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/** 后处理列表分页查询（V4.30 M2.3） */
@Data
public class PolishPageDTO {
    private Integer pageNum = 1;
    private Integer pageSize = 10;
    @NotNull(message = "projectId 不能为空")
    private Long projectId;
    /** ENUM / REF，空表示全部 */
    private String targetKind;
    /** PENDING / APPLIED / SKIPPED / REJECTED，空表示全部 */
    private String status;
}
