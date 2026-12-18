package com.codegen.dto;

import lombok.Data;

/** 召回日志分页（V7.30 M3.1） */
@Data
public class MemoryRecallLogPageDTO {
    private Integer pageNum = 1;
    private Integer pageSize = 20;
    private Long projectId;
}
