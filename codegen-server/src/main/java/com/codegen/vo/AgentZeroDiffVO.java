package com.codegen.vo;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/** V10.5 零 diff 验证结果：SHARED（开关 OFF 直写）vs ISOLATED+merge 两棵产物树逐字节对比。 */
@Data
public class AgentZeroDiffVO {

    private Long runId;

    private String runNo;

    /** ZERO_DIFF / DIFF */
    private String verdict;

    private Integer sharedFiles;

    private Integer isolatedFiles;

    private String sharedDigest;

    private String isolatedDigest;

    private Integer mismatchCount;

    /** 差异明细（最多 20 条） */
    private List<String> mismatches = new ArrayList<>();

    private Integer conflictTotal;

    private Integer mergedTotal;

    private Long durationMs;

    private String sharedDir;

    private String isolatedDir;
}
