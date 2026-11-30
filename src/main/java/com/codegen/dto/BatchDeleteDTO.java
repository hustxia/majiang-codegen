package com.codegen.dto;

import lombok.Data;

import java.util.List;

/** 批量删除入参：ID 全部字符串化 */
@Data
public class BatchDeleteDTO {
    private String bizType;
    private List<String> ids;
    private String mode;
    private String idempotencyKey;
}
