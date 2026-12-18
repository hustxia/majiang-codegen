package com.codegen.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.util.List;

/** 触发巡检返回（V4.30 M2.4） */
@Data
public class InspectRunVO {
    @JsonSerialize(using = ToStringSerializer.class)
    private Long taskId;
    private Boolean dryRun;
    /** dryRun 时为将巡检的页面清单；实跑时为已落库的页面结果 id 列表 */
    private List<String> pages;
    private Integer pageTotal;
    private Integer pagePass;
    private Integer pageFail;
    private String status;
    private String errorMsg;
}
