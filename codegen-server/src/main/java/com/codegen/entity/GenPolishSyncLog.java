package com.codegen.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.codegen.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 后处理三处同步留痕（V4.30 M2.3）。
 *
 * <p>每次 apply 记录后端枚举类 / 前端字典 / 数据字典表三处写入状态，
 * dryRun=true 的预览也留痕但不写盘。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gen_polish_sync_log")
public class GenPolishSyncLog extends BaseEntity {

    public static final String RESULT_SUCCESS = "SUCCESS";
    public static final String RESULT_SKIPPED = "SKIPPED";
    public static final String RESULT_FAILED = "FAILED";

    private Long projectId;
    private Long candidateId;
    private Long columnId;
    private String targetKind;
    private String target;
    private Boolean dryRun;
    private Boolean backendOk;
    private Boolean frontendOk;
    private Boolean dictOk;
    private String result;
    private String errorMsg;
}
