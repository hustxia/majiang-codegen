package com.codegen.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.codegen.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 集成发布交付链台账（V4.30 W13 / V9.30）。
 *
 * <p>一条链 = 一次「门禁→巡检→签名」出厂联调。状态机：
 * INIT → GATE_FAIL / GATE_PASS → INSPECT_PASS → SIGNED；任意未签名态可 REJECTED。终态禁改。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gen_release_chain")
public class GenReleaseChain extends BaseEntity {

    public static final String STATUS_INIT = "INIT";
    public static final String STATUS_GATE_FAIL = "GATE_FAIL";
    public static final String STATUS_GATE_PASS = "GATE_PASS";
    public static final String STATUS_INSPECT_PASS = "INSPECT_PASS";
    public static final String STATUS_SIGNED = "SIGNED";
    public static final String STATUS_REJECTED = "REJECTED";

    /** 项目 id（sys_project.id） */
    private Long projectId;

    /** 关联流水线 id（可选） */
    private Long pipelineId;

    /** 链名称 */
    private String chainName;

    /** 门禁扫描表 ID 清单，逗号分隔 */
    private String tableIds;

    /** 链状态：INIT/GATE_FAIL/GATE_PASS/INSPECT_PASS/SIGNED/REJECTED */
    private String status;

    /** 门禁报告 id（gen_quality_report.id） */
    private Long gateReportId;

    /** 门禁卡点：PASS/FAIL */
    private String gateStatus;

    /** 门禁 BLOCKER 数 */
    private Integer blockerCount;

    /** 巡检任务 id（gen_inspect_task.id） */
    private Long inspectTaskId;

    /** 巡检卡点：PASS/FAIL/PENDING */
    private String inspectStatus;

    /** 签名 id（gen_inspect_signature.id） */
    private Long signatureId;

    /** 签名结论 PASS/REJECT */
    private String signConclusion;

    /** 签名人 */
    private String signBy;

    /** 门禁完成时间 */
    private LocalDateTime gateTime;

    /** 巡检完成时间 */
    private LocalDateTime inspectTime;

    /** 签名时间 */
    private LocalDateTime signTime;

    /** 最近一次卡点回显 */
    private String lastMsg;
}
