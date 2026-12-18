package com.codegen.vo;

import lombok.Data;

import java.util.List;

/** V10.10 SBOM 详情 VO */
@Data
public class SupplySbomVO {

    private Long sbomId;
    private String projectName;
    private String format;
    private Integer componentCnt;
    private String digest;
    private List<Comp> components;

    @Data
    public static class Comp {
        private String name;
        private String version;
        private String purl;
        private String license;
        private String risk;
    }
}
