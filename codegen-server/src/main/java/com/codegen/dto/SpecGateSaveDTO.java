package com.codegen.dto;

import lombok.Data;

/** V10.3 卡点配置保存入参。 */
@Data
public class SpecGateSaveDTO {

    private Long projectId;

    /** 必需工件类型逗号分隔，为空则默认五类全必需 */
    private String requiredTypes;

    private Integer gateEnabled;

    private String remark;
}
