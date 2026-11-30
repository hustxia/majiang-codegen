package com.codegen.dto;

import lombok.Data;

/** 记忆分页查询（V7.30 M3.1） */
@Data
public class MemoryPageDTO {
    private Integer pageNum = 1;
    private Integer pageSize = 20;
    private Long projectId;
    private String layer;
    private String status;
    private String keyword;
}
