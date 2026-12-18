package com.codegen.vo;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/** V10.5 编排计划：4 个 Writer 的文件域与域重叠自检结果（重叠数恒为 0）。 */
@Data
public class AgentPlanVO {

    private Integer writerTotal;

    private List<AgentWriterVO> writers = new ArrayList<>();

    /** 两两域前缀互为前缀的对数，正常为 0 */
    private Integer overlapCount = 0;

    private Boolean zeroOverlap = true;

    /** worktree 根目录 */
    private String baseDir;

    /** 编排规则说明（前端展示） */
    private List<String> rules = new ArrayList<>();
}
