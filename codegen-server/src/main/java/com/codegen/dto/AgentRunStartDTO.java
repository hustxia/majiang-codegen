package com.codegen.dto;

import lombok.Data;

/** V10.5 隔离式多 Agent 编排运行入参（SHARED / ISOLATED 共用；参数同时决定 Writer 渲染结果）。 */
@Data
public class AgentRunStartDTO {

    /** 项目 ID，0=平台演练 */
    private Long projectId;

    /** ISOLATED（worktree 隔离 + 单点收口）/ SHARED（开关 OFF 直写，旧路径） */
    private String mode;

    /** 可选：主目录绝对路径；留空用 {base}/{runNo}/main（隔离）或 {base}/{runNo}/shared（直写） */
    private String targetDir;

    /** 演练渲染参数：项目名（demo） */
    private String project;

    /** 包名（com.demo） */
    private String pkg;

    /** 应用名（Demo） */
    private String appName;

    /** 后端端口（8080） */
    private Integer serverPort;

    /** 前端端口（5173） */
    private Integer webPort;

    /** 是否微服务形态（true） */
    private Boolean micro;

    /** 是否开启图表能力包（true） */
    private Boolean chartEnabled;

    /** 网关前缀（/api） */
    private String gwPrefix;
}
