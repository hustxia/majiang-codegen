package com.codegen.vo;

import lombok.Data;

/** V10.10 供应链安全总览 */
@Data
public class SupplySummaryVO {

    private Long scanTotal = 0L;
    private Long sbomTotal = 0L;
    private Long passCount = 0L;
    private Long warnCount = 0L;
    private Long blockCount = 0L;
    private Long criticalCount = 0L;
    private Long secretHitTotal = 0L;
    private Long waivedTotal = 0L;
    /** SBOM 覆盖率（%）：每个扫描都有 SBOM → 100 */
    private Double sbomCoveragePct = 0.0;
}
