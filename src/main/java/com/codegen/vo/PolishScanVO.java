package com.codegen.vo;

import lombok.Data;

import java.time.LocalDateTime;

/** 后处理扫描结果 VO（V4.30 M2.3） */
@Data
public class PolishScanVO {
    private Integer enumCount;
    private Integer refCount;
    private LocalDateTime scanTime;
}
