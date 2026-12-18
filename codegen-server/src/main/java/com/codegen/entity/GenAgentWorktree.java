package com.codegen.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.codegen.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * Writer 独立 worktree 台账（V10.5）；一个 Writer 一次运行一行。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gen_agent_worktree")
public class GenAgentWorktree extends BaseEntity {

    private Long runId;

    /** W_OPS / W_OBS / W_CLOUD / W_FRONT */
    private String writerCode;

    private String writerName;

    /** 文件域前缀，逗号分隔 */
    private String domain;

    private String worktreePath;

    /** DONE / MERGED / FAILED */
    private String status;

    private Integer fileCount;

    private String digest;

    private Integer conflictCount;

    private Long durationMs;

    private String errorMsg;
}
