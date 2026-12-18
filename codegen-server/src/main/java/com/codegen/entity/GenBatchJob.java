package com.codegen.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.codegen.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/** 批量操作批次主表 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gen_batch_job")
public class GenBatchJob extends BaseEntity {

    public static final String STATUS_INIT = "INIT";
    public static final String STATUS_RUNNING = "RUNNING";
    public static final String STATUS_SUCCESS = "SUCCESS";
    public static final String STATUS_PARTIAL = "PARTIAL";
    public static final String STATUS_FAILED = "FAILED";
    public static final String MODE_SHARD = "SHARD";
    public static final String MODE_ALL = "ALL_OR_NOTHING";

    private String batchNo;
    private String bizType;
    private String operation;
    private String mode;
    private String status;
    private Integer totalRows;
    private Integer okRows;
    private Integer failRows;
    private Integer totalShards;
    private Integer doneShards;
    private String idempotencyKey;
    private String fingerprint;
    private String requestBy;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private String failSummary;
}
