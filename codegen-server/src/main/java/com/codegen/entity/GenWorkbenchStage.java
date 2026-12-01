package com.codegen.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.codegen.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/** AI 生成工作台编排阶段明细（一运行 8 步，V9.35） */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gen_workbench_stage")
public class GenWorkbenchStage extends BaseEntity {

    public static final String KEY_SPEC = "SPEC";
    public static final String KEY_GUARDRAIL = "GUARDRAIL";
    public static final String KEY_GENERATE = "GENERATE";
    public static final String KEY_POLISH = "POLISH";
    public static final String KEY_GATE = "GATE";
    public static final String KEY_INSPECT = "INSPECT";
    public static final String KEY_CONVERGE = "CONVERGE";
    public static final String KEY_SIGN = "SIGN";

    public static final String S_PENDING = "PENDING";
    public static final String S_RUNNING = "RUNNING";
    public static final String S_WAIT_HUMAN = "WAIT_HUMAN";
    public static final String S_PASS = "PASS";
    public static final String S_FAIL = "FAIL";
    public static final String S_SKIPPED = "SKIPPED";

    private Long runId;
    private String stageKey;
    private String stageName;
    private Integer stageOrder;
    private Integer isHumanGate;
    private String status;
    private String message;
    /** AI 辅助建议（V9.37）：卡点处自动生成，仅展示不落盘自动处理 */
    private String suggestion;
    private Long refId;
    private String refDesc;
    private Long durationMs;
    private LocalDateTime startedAt;
    private LocalDateTime finishedAt;
}
