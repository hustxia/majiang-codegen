package com.codegen.vo;

import lombok.Data;

import java.util.List;

/** V10.10 供应链扫描结果 VO */
@Data
public class SupplyScanVO {

    private Long scanId;
    private Long sbomId;
    private String projectName;
    private Integer componentCount;
    private Integer coveragePct;
    private String sbomDigest;
    private Integer vulnCritical;
    private Integer vulnHigh;
    private Integer vulnWarn;
    private Integer secretHits;
    private Integer waivedCount;
    private String verdict;
    private List<ComponentVO> components;
    private List<FindingVO> findings;

    @Data
    public static class ComponentVO {
        private String name;
        private String version;
        private String purl;
        private String risk;
    }

    @Data
    public static class FindingVO {
        private String type;
        private String name;
        private String severity;
        private String cve;
        private String location;
        private String title;
        private String status;
        private String key;
    }
}
