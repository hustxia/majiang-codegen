package com.codegen.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.codegen.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * 巡检页面结果（V4.30 M2.4 / V9.29）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gen_inspect_page")
public class GenInspectPage extends BaseEntity {

    public static final String STATUS_PENDING = "PENDING";
    public static final String STATUS_PASS = "PASS";
    public static final String STATUS_FAIL = "FAIL";
    public static final String STATUS_ERROR = "ERROR";
    public static final String STATUS_BASELINE_MISSING = "BASELINE_MISSING";

    private Long taskId;
    private String pagePath;
    private String pageName;
    private String title;
    private String status;
    private Integer consoleErr;
    private Integer pageErr;
    private Integer httpErr;
    private Integer failedReq;
    /** 空表格异常：表格0行且分页显示 N>0 */
    private Boolean emptyTable;
    private BigDecimal visualDiff;
    private Boolean visualBreak;
    private String screenshot;
    private String consoleDetail;
    private Integer durationMs;
}
