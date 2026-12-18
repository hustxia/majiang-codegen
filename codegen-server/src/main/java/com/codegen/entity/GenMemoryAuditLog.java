package com.codegen.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.codegen.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 记忆审计日志（V10.6）：写入 / 读取 / 拒绝 / 清理均可追溯。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gen_memory_audit_log")
public class GenMemoryAuditLog extends BaseEntity {

    public static final String ACT_CAPTURE = "CAPTURE";
    public static final String ACT_CREATE = "CREATE";
    public static final String ACT_UPDATE = "UPDATE";
    public static final String ACT_TOGGLE = "TOGGLE";
    public static final String ACT_DELETE = "DELETE";
    public static final String ACT_RECALL = "RECALL";
    public static final String ACT_PURGE = "PURGE";
    public static final String ACT_VERIFY = "VERIFY";
    public static final String ACT_POLICY_SAVE = "POLICY_SAVE";
    public static final String ACT_DENY = "DENY";

    public static final String RESULT_OK = "OK";
    public static final String RESULT_DENY = "DENY";
    public static final String RESULT_FAIL = "FAIL";
    public static final String RESULT_CLEARED = "CLEARED";
    public static final String RESULT_LEAKED = "LEAKED";

    private Long projectId;
    private String action;
    private String targetType;
    private String targetId;
    private String sourceType;
    private String result;
    private String detail;
}
