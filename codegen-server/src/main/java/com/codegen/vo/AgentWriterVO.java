package com.codegen.vo;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/** V10.5 编排计划中的单个 Writer 规格（含运行期解析后的文件域前缀）。 */
@Data
public class AgentWriterVO {

    private String code;

    private String name;

    private String desc;

    private String domainDesc;

    /** 文件域前缀（相对目标根，已替换 {pkg}） */
    private List<String> domains = new ArrayList<>();
}
