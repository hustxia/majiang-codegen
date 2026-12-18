package com.codegen.vo;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * V10.4 行级审查注释报告：同一报告内按文件分组，文件内按行号升序，
 * 每行带 ❌/✅ 片段与人工反馈状态（G2 判据：带行号的审查报告）。
 */
@Data
public class ReviewAnnotationVO {

    private Long reportId;

    private Long projectId;

    private String status;

    private Integer issueCount = 0;

    private Integer fileCount = 0;

    private List<FileGroup> files = new ArrayList<>();

    @Data
    public static class FileGroup {

        private String filePath;

        private Integer issueCount = 0;

        private Integer detCount = 0;

        private Integer llmCount = 0;

        private List<LineAnnotation> lines = new ArrayList<>();
    }

    @Data
    public static class LineAnnotation {

        private Long issueId;

        private Long lineNo;

        private String ruleId;

        private String ruleTitle;

        /** DET / LLM */
        private String engine;

        /** BLOCKER / WARN */
        private String severity;

        private String message;

        private String badSnippet;

        private String fixSnippet;

        /** CONFIRMED / FALSE_POSITIVE / null（未反馈） */
        private String feedbackVerdict;

        private String feedbackReason;
    }
}
