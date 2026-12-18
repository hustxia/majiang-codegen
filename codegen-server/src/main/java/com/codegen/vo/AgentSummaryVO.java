package com.codegen.vo;

import lombok.Data;

/** V10.5 编排总览。 */
@Data
public class AgentSummaryVO {

    private Long runTotal = 0L;

    /** 已单点收口（MERGED）的运行数 */
    private Long mergedTotal = 0L;

    /** 隔离写盘完成待收口（ISOLATED_READY） */
    private Long pendingMergeTotal = 0L;

    /** 开关 OFF 直写（SHARED_DONE）的运行数 */
    private Long sharedDoneTotal = 0L;

    private Long zeroDiffPassed = 0L;

    private Long zeroDiffFailed = 0L;

    /** 所有运行累计冲突数 */
    private Long conflictTotal = 0L;

    /** 所有运行累计越域被拒路径数 */
    private Long violationTotal = 0L;

    private Long fileTotal = 0L;

    private Integer writerTotal = 0;

    private String baseDir;
}
