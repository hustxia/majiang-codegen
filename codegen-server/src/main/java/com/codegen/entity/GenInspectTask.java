package com.codegen.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.codegen.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 截图验收巡检任务（V4.30 M2.4 / V9.29）。
 *
 * <p>一个任务对应一次对指定生成工程的巡检：baseUrl + 页面清单 + 视觉阈值。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gen_inspect_task")
public class GenInspectTask extends BaseEntity {

    public static final String STATUS_PENDING = "PENDING";
    public static final String STATUS_RUNNING = "RUNNING";
    public static final String STATUS_SUCCESS = "SUCCESS";
    public static final String STATUS_FAILED = "FAILED";

    public static final String CONCLUSION_PASS = "PASS";
    public static final String CONCLUSION_REJECT = "REJECT";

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
    private LocalDateTime signTime;
}
