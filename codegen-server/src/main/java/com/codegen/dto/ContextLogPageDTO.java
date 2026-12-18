package com.codegen.dto;

import lombok.Data;

/** V10.7 压缩评测记录分页入参 */
@Data
public class ContextLogPageDTO {

    private Integer pageNum = 1;
    private Integer pageSize = 10;
    private String scene;
}
