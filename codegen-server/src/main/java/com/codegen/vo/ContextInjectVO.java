package com.codegen.vo;

import lombok.Data;

import java.util.List;

/** V10.7 规范注入结果 VO */
@Data
public class ContextInjectVO {

    private List<SpecHitVO> hits;
    private String injected;
    private Integer injectedTokens;
    private Integer skippedTokens;
    private List<String> reasons;

    @Data
    public static class SpecHitVO {
        private String snippetKey;
        private String title;
        private Integer tokenCost;
    }
}
