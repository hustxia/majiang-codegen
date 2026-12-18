package com.codegen.dto;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

/** V10.10 供应链扫描入参 */
@Data
public class SupplyScanDTO {

    private Long projectId = 0L;
    private String projectName = "generated-project";

    @NotEmpty(message = "依赖清单不能为空")
    private List<DepDTO> deps;

    private List<SnippetDTO> codeSnippets;

    /** 已申诉发现的 key（waive 接口返回的 key） */
    private List<String> waiveIds;

    @Data
    public static class DepDTO {
        private String name;
        private String version;
    }

    @Data
    public static class SnippetDTO {
        private String file;
        private Integer line;
        private String text;
    }
}
