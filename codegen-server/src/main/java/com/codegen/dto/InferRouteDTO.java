package com.codegen.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/** V10.8 路由决策入参 */
@Data
public class InferRouteDTO {

    @NotBlank(message = "任务类型不能为空")
    private String taskType;

    private String sensitivity = "NORMAL";
    private String content;
    private Boolean offline = false;
    private Boolean localCapable = true;
    /** 模拟本地执行失败（回落演练） */
    private Boolean localWillFail = false;
}
