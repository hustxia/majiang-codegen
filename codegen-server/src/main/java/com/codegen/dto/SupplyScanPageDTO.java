package com.codegen.dto;

import lombok.Data;

/** V10.10 扫描台账分页入参 */
@Data
public class SupplyScanPageDTO {

    private Integer pageNum = 1;
    private Integer pageSize = 10;
    private String verdict;
}
