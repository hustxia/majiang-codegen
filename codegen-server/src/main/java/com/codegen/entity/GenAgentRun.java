package com.codegen.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.codegen.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 隔离式多 Agent 编排运行台账（V10.5）；一次运行 = 4 个 Writer 并行（各自 worktree）+ 单点收口。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gen_agent_run")
public class GenAgentRun extends BaseEntity {

    private String runNo;

    private Long projectId;

    /** RUN（编排运行）/ ZERO_DIFF（零 diff 验证） */
    private String purpose;

    /** ISOLATED（worktree 隔离）/ SHARED（开关 OFF 直写） */
    private String mode;

    /** 运行期包名（如 com.demo）；收口时按它解析文件域做二次校验 */
    private String pkg;

    /** ISOLATED_READY / MERGED / SHARED_DONE / VERIFIED_ZERO_DIFF / VERIFIED_DIFF / FAILED */
    private String status;

    private Integer writerTotal;

    private Integer fileTotal;

    private Integer mergedTotal;

    private Integer conflictTotal;

    private Integer domainViolationTotal;

    private String treeDigest;

    /** ZERO_DIFF / DIFF，仅零 diff 验证运行有值 */
    private String diffVerdict;

    private Long durationMs;

    private String baseDir;

    private String targetDir;

    private String summary;
}
