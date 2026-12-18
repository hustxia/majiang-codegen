package com.codegen.vo;

import lombok.Data;

/** V10.5 Writer 独立 worktree 台账 VO。 */
@Data
public class AgentWorktreeVO {

    private Long id;

    private Long runId;

    private String writerCode;

    private String writerName;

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
