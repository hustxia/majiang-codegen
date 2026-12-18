package com.codegen.vo;

import lombok.Data;

/** 批次提交回执：replay=true 表示幂等回放，未重复执行 */
@Data
public class BatchSubmitVO {
    private String batchNo;
    private Integer totalRows;
    private String mode;
    private Boolean replay;
}
