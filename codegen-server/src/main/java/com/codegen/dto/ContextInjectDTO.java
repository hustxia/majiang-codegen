package com.codegen.dto;

import lombok.Data;

/** V10.7 规范热注入入参 */
@Data
public class ContextInjectDTO {

    private String scene = "FRONTEND";

    /** 生成文件清单/片段描述；空则按场景注入全部启用片段 */
    private String files;

    /** token 预算上限；0 表示不限 */
    private Integer budget = 0;
}
