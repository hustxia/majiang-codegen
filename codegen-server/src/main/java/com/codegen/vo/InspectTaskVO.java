package com.codegen.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.math.BigDecimal;

/** 巡检任务 VO（V4.30 M2.4）；Long 主键字符串下发 */
@Data
public class InspectTaskVO {
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long projectId;
    private String taskName;
    private String baseUrl;
    private Integer pageLimit;
    private BigDecimal threshold;
    private String status;
    private Integer pageTotal;
    private Integer pagePass;
    private Integer pageFail;
    private Integer consoleErr;
    private Integer pageErr;
    private Integer httpErr;
    private Integer emptyTable;
    private Integer visualBreak;
    private String errorMsg;
    private String conclusion;
    private String opinion;
    private String signBy;
    private String signTime;
    private String createTime;
    /** 通过率 = pagePass / (pagePass+pageFail)，分母 0 时为 null（前端显示 —） */
    private BigDecimal passRate;
}
