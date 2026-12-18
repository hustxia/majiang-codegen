package com.codegen.dto;

import lombok.Data;

import java.util.List;
import java.util.Map;

/** CSV 导入提交入参：headerMap 把 CSV 列名映射到实体字段 */
@Data
public class BatchImportCommitDTO {
    private String batchNo;
    private String bizType;
    private Map<String, String> headerMap;
    private List<Map<String, String>> rows;
    private String mode;
    private String idempotencyKey;
}
