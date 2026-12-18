package com.codegen.vo;

import lombok.Data;

/** V10.9 视觉交付总览 */
@Data
public class VisualSummaryVO {

    private Long deliveryTotal = 0L;
    private Long passCount = 0L;
    private Long failCount = 0L;
    private Long reproducibleCount = 0L;
    private Long verifyOkCount = 0L;
    private Long diffFrameTotal = 0L;
}
