package com.codegen.vo;

import lombok.Data;

/** 记忆看板汇总（V7.30 M3.1） */
@Data
public class MemoryOverviewVO {
    private long total;
    private long fact;
    private long episode;
    private long working;
    private long enabled;
    private long disabled;
    private long captured7d;
    private String lastCaptureTime;
}
