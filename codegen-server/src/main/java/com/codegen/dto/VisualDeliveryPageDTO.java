package com.codegen.dto;

import lombok.Data;

/** V10.9 交付记录分页入参 */
@Data
public class VisualDeliveryPageDTO {

    private Integer pageNum = 1;
    private Integer pageSize = 10;
    private String verdict;
}
