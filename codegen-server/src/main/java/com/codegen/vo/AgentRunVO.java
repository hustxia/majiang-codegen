package com.codegen.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** V10.5 编排运行 VO（列表不带 worktrees，详情带 4 个 worktree）。 */
@Data
public class AgentRunVO {

    private Long id;

    private String runNo;

    private Long projectId;

    /** RUN / ZERO_DIFF */
    private String purpose;

    /** ISOLATED / SHARED */
    private String mode;

    /** ISOLATED_READY / MERGED / SHARED_DONE / VERIFIED_ZERO_DIFF / VERIFIED_DIFF / FAILED */
    private String status;

    private Integer writerTotal;

    private Integer fileTotal;

    private Integer mergedTotal;

    private Integer conflictTotal;

    private Integer domainViolationTotal;

    private String treeDigest;

    private String diffVerdict;

    private Long durationMs;

    private String baseDir;

    private String targetDir;

    private String summary;

    private LocalDateTime createTime;

    private List<AgentWorktreeVO> worktrees = new ArrayList<>();
}
