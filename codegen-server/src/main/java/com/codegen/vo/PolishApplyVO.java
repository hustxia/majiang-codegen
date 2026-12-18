package com.codegen.vo;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/** 后处理应用结果 VO（V4.30 M2.3） */
@Data
public class PolishApplyVO {
    private Integer success = 0;
    private Integer skipped = 0;
    private Integer failed = 0;
    private Boolean dryRun = true;
    private List<String> errors = new ArrayList<>();
}
