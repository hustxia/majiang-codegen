package com.codegen.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

/** 交付链汇总（V4.30 W13 / V9.30） */
@Data
public class ReleaseOverviewVO {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long projectId;

    private Long chainTotal = 0L;
    private Long signed = 0L;
    private Long rejected = 0L;
    private Long gateFail = 0L;
    private Long inProgress = 0L;
    private String latestTime;
}
