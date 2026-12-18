package com.codegen.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/** 创建交付链（V4.30 W13 / V9.30 F-02） */
@Data
public class ReleaseChainCreateDTO {

    @NotNull(message = "projectId 不能为空")
    private Long projectId;

    @NotBlank(message = "chainName 不能为空")
    @Size(max = 128, message = "chainName 最长 128")
    private String chainName;

    /** 门禁扫描表 ID 清单（可空，后续卡点补填） */
    private List<Long> tableIds;

    /** 关联流水线 id（可选） */
    private Long pipelineId;
}
