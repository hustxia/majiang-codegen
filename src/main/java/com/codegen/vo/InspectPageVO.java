package com.codegen.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.math.BigDecimal;

/** 巡检页面结果 VO（V4.30 M2.4） */
@Data
public class InspectPageVO {
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long taskId;
    private String pagePath;
    private String pageName;
    private String title;
    private String status;
    private Integer consoleErr;
    private Integer pageErr;
    private Integer httpErr;
    private Integer failedReq;
    private Boolean emptyTable;
    private BigDecimal visualDiff;
    private Boolean visualBreak;
    private String screenshot;
    private String consoleDetail;
    private Integer durationMs;
    private String createTime;
}
