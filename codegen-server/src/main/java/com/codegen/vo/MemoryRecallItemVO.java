package com.codegen.vo;

import lombok.Data;

/** 单条召回命中（V7.30 M3.1） */
@Data
public class MemoryRecallItemVO {
    private String id;
    private String title;
    private String layer;
    private String kind;
    private String contentMd;
    private double score;
}
