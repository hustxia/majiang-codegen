package com.codegen.vo;

import lombok.Data;

import java.util.List;

/** 召回结果（V7.30 M3.1） */
@Data
public class MemoryRecallVO {
    private List<MemoryRecallItemVO> items;
    /** 可直接贴给 Agent 的 Markdown 注入文本 */
    private String injectText;
    private long costMs;
    private boolean truncated;
}
