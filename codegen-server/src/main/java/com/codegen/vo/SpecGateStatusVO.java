package com.codegen.vo;

import lombok.Data;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** V10.3 Spec-First 工件放行状态看板 VO。 */
@Data
public class SpecGateStatusVO {

    private Long projectId;

    /** 是否放行 */
    private boolean allowed;

    /** 卡点是否启用 */
    private boolean gateEnabled;

    /** 必需工件类型 */
    private List<String> requiredTypes = new ArrayList<>();

    /** 阻断放行的工件类型（未 CONFIRMED） */
    private List<String> blocking = new ArrayList<>();

    /** 每类工件的最新状态摘要：type -> {version,status,confirmedVersion,confirmed} */
    private Map<String, Object> artifacts = new LinkedHashMap<>();

    private String reason;
}
