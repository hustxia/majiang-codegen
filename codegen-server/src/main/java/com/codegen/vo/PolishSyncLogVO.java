package com.codegen.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.time.LocalDateTime;

/** 后处理同步留痕 VO（V4.30 M2.3） */
@Data
public class PolishSyncLogVO {
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long candidateId;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long columnId;
    private String targetKind;
    private String target;
    private Boolean dryRun;
    private Boolean backendOk;
    private Boolean frontendOk;
    private Boolean dictOk;
    private String result;
    private String errorMsg;
    private LocalDateTime createTime;
}
