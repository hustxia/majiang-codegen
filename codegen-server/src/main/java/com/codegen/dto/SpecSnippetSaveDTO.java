package com.codegen.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/** V10.7 规范片段保存入参 */
@Data
public class SpecSnippetSaveDTO {

    private Long id;

    @NotBlank(message = "snippetKey 不能为空")
    private String snippetKey;

    private String title;
    private String scene = "FRONTEND";
    private String content;
    private Integer tokenCost = 0;
    private Integer priority = 100;
    private Integer enabled = 1;
}
