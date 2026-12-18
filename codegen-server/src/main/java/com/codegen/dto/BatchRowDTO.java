package com.codegen.dto;

import lombok.Data;

import java.util.Map;

/** 批量单行入参：rowNo 用于失败明细定位，fields 只含要写的字段 */
@Data
public class BatchRowDTO {
    private Integer rowNo;
    /** 业务主键（字符串，避免 JS 精度丢失）；新增时可为空 */
    private String id;
    private Map<String, Object> fields;
}
