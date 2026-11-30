package com.codegen.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.codegen.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 批量操作幂等记录（DB 唯一索引兜底） */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gen_batch_idempotency")
public class GenBatchIdempotency extends BaseEntity {

    private String idempotencyKey;
    private String fingerprint;
    private String batchNo;
    private String status;
    private String responseJson;
}
