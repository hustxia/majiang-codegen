package com.codegen.vo;

import lombok.Data;

import java.util.List;

/** V10.9 渲染结果 VO */
@Data
public class VisualRenderVO {

    private Long deliveryId;
    private String title;
    private Integer frameCount;
    private String manifestDigest;
    private String signature;
    private Integer diffFrames;
    private Boolean reproducible;
    private Boolean verifyOk;
    private String verdict;
    private List<FrameVO> frames;
    private List<DiffVO> diffs;

    @Data
    public static class FrameVO {
        private Integer frameNo;
        private String page;
        private String description;
        private String digest;
        private String baselineDigest;
        private Integer diff;
    }

    @Data
    public static class DiffVO {
        private Integer frameNo;
        private String baselineDigest;
        private String currentDigest;
    }
}
