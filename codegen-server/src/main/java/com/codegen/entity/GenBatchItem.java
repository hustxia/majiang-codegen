package com.codegen.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.codegen.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 批量操作逐条明细 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gen_batch_item")
public class GenBatchItem extends BaseEntity {

    public static final String STATUS_SUCCESS = "SUCCESS";
    public static final String STATUS_FAILED = "FAILED";
    public static final String STATUS_SKIPPED = "SKIPPED";

    private String batchNo;
    private Integer rowNo;
    private String bizId;
    private String operation;
    private String status;
    private String failReason;
    private String rawJson;
    private String resultId;
}
