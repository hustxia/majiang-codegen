package com.codegen.vo;

import com.codegen.entity.GenMemoryItem;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 记忆条目 VO（V7.30 M3.1） */
@Data
@EqualsAndHashCode(callSuper = true)
public class MemoryItemVO extends GenMemoryItem {
    /** 已过期的 WORKING 层召回时降权 */
    private boolean expired;
}
