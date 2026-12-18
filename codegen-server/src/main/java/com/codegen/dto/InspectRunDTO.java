package com.codegen.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/** 触发巡检（V4.30 M2.4） */
@Data
public class InspectRunDTO {
    @NotNull(message = "taskId 不能为空")
    private Long taskId;
    /** true=只返回将巡检的页面清单不写盘；false=真实启动浏览器逐页巡检 */
    private Boolean dryRun = false;
}
