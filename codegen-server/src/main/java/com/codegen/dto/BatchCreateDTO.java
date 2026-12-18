package com.codegen.dto;

import lombok.Data;

import java.util.List;

/** 批量新增 / 修改统一入参 */
@Data
public class BatchCreateDTO {
    private String bizType;
    /** CREATE / UPDATE */
    private String operation;
    /** SHARD / ALL_OR_NOTHING */
    private String mode;
    /** 调用方幂等键（必填） */
    private String idempotencyKey;
    private List<BatchRowDTO> rows;
}
