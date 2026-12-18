package com.codegen.vo;

import lombok.Data;

/** 自动捕获结果（V7.30 M3.1） */
@Data
public class MemoryCaptureVO {
    private int added;
    private int skipped;
    private int constitutionSlices;
    private int gateIssues;
    private int inspectSigns;
    private int releaseSigns;

    /** V10.6：被治理拦截的数量（白名单拒绝的来源数 + 凭据扫描跳过的条目数） */
    private int blocked;

    /** V10.6：被写入白名单拒绝的来源类型列表 */
    private java.util.List<String> blockedSources = new java.util.ArrayList<>();
}
