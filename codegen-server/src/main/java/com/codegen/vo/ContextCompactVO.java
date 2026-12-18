package com.codegen.vo;

import lombok.Data;

import java.util.List;
import java.util.Set;

/** V10.7 压缩结果 VO */
@Data
public class ContextCompactVO {

    private String compressed;
    private Integer rawChars;
    private Integer compressedChars;
    private Integer rawTokens;
    private Integer compressedTokens;
    private Double reductionPct;
    private Set<String> variables;
    private Boolean contractOk;
    private List<String> steps;
    private Long logId;
}
