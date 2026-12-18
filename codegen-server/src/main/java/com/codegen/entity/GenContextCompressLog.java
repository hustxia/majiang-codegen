package com.codegen.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.codegen.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 上下文压缩评测记录（V10.7） */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gen_context_compress_log")
public class GenContextCompressLog extends BaseEntity {

    public static final String SCENE_FRONTEND = "FRONTEND";
    public static final String SCENE_BACKEND = "BACKEND";
    public static final String SCENE_GENERAL = "GENERAL";

    private String scene;
    private Integer rawChars;
    private Integer compressedChars;
    private Integer rawTokens;
    private Integer compressedTokens;
    /** token 降幅百分比 */
    private java.math.BigDecimal reductionPct;
    private Integer variableCount;
    /** 1 通过 / 0 失败 */
    private Integer contractOk;
    private Integer injectedTokens;
    private Integer specHits;
    /** 压缩步骤明细（JSON 数组文本） */
    private String steps;
    private Integer costMs;
}
