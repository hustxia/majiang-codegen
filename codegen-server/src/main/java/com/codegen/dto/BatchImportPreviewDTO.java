package com.codegen.dto;

import lombok.Data;

/** CSV 导入预览入参：content 为完整 CSV 文本 */
@Data
public class BatchImportPreviewDTO {
    private String fileName;
    private String content;
    private String bizType;
}
