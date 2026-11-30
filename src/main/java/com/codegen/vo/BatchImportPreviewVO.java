package com.codegen.vo;

import lombok.Data;

import java.util.List;
import java.util.Map;

/** CSV 预览：错误行标红由前端按 errorRows 集合渲染 */
@Data
public class BatchImportPreviewVO {
    private String fileName;
    private List<String> headers;
    private List<Map<String, String>> rows;
    private Integer validRows;
    private Integer errorRows;
    private List<BatchItemVO> errors;
    private String previewToken;
}
