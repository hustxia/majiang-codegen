package com.codegen.service.impl;

import com.codegen.common.exception.BusinessException;
import com.codegen.dto.WorkbenchDTO;
import com.codegen.entity.GenMcpCallLog;
import com.codegen.entity.GenSpecArtifact;
import com.codegen.mapper.GenMcpCallLogMapper;
import com.codegen.service.GenConvergeService;
import com.codegen.service.GenMcpService;
import com.codegen.service.GenPipelineService;
import com.codegen.service.GenSpecService;
import com.codegen.service.WorkbenchService;
import com.codegen.vo.GenMcpToolDefinition;
import com.codegen.vo.WorkbenchVO.RunDetailVO;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * MCP 工具调用服务。
 */
@Service
public class GenMcpServiceImpl implements GenMcpService {

    private static final List<GenMcpToolDefinition> TOOLS = List.of(
            new GenMcpToolDefinition("codegen_spec_save", "保存 SDD 规格工件新版本", """
                    {
                      "type":"object",
                      "properties":{
                        "projectId":{"type":"integer","description":"项目ID"},
                        "artifactType":{"type":"string","enum":["CONSTITUTION","SPEC","PLAN","TABLES","TASKS"]},
                        "title":{"type":"string"},
                        "yamlMeta":{"type":"string","description":"结构化元数据JSON字符串"},
                        "contentMd":{"type":"string","description":"Markdown正文"},
                        "structuredJson":{"type":"string","description":"期望清单JSON字符串"},
                        "confirmed":{"type":"boolean","const":true,"description":"必须显式确认为true"}
                      },
                      "required":["projectId","artifactType","title","confirmed"],
                      "additionalProperties":false
                    }
                    """, true),
            new GenMcpToolDefinition("codegen_spec_confirm", "确认 SDD 规格工件", """
                    {
                      "type":"object",
                      "properties":{
                        "artifactId":{"type":"integer","description":"工件ID"},
                        "confirmed":{"type":"boolean","const":true,"description":"必须显式确认为true"}
                      },
                      "required":["artifactId","confirmed"],
                      "additionalProperties":false
                    }
                    """, true),
            new GenMcpToolDefinition("codegen_converge_run", "执行 Converge 规格对账", """
                    {
                      "type":"object",
                      "properties":{
                        "projectId":{"type":"integer","description":"项目ID"},
                        "confirmed":{"type":"boolean","const":true,"description":"必须显式确认为true"}
                      },
                      "required":["projectId","confirmed"],
                      "additionalProperties":false
                    }
                    """, true),
            new GenMcpToolDefinition("codegen_pipeline_run", "启动已确认的生成流水线", """
                    {
                      "type":"object",
                      "properties":{
                        "pipelineId":{"type":"integer","description":"流水线任务ID"},
                        "confirmed":{"type":"boolean","const":true,"description":"必须显式确认为true"}
                      },
                      "required":["pipelineId","confirmed"],
                      "additionalProperties":false
                    }
                    """, true),
            new GenMcpToolDefinition("codegen_pipeline_status", "查询生成流水线任务状态与步骤", """
                    {
                      "type":"object",
                      "properties":{
                        "pipelineId":{"type":"integer","description":"流水线任务ID"}
                      },
                      "required":["pipelineId"],
                      "additionalProperties":false
                    }
                    """, false),
            // V9.37: 工作台 8 阶段编排 MCP 工具
            new GenMcpToolDefinition("codegen_workbench_run", "启动并自动推进工作台 8 阶段编排（遇卡点可自动批准）", """
                    {
                      "type":"object",
                      "properties":{
                        "runId":{"type":"integer","description":"工作台运行ID"},
                        "confirmGuardrail":{"type":"boolean","description":"GUARDRAIL 卡点是否自动批准（默认 true，使用 AI 建议作为 remark）"},
                        "confirmGate":{"type":"boolean","description":"GATE 卡点是否自动批准（默认 true，APPROVE 所有 BLOCKER）"},
                        "confirmed":{"type":"boolean","const":true,"description":"必须显式确认为true"}
                      },
                      "required":["runId","confirmed"],
                      "additionalProperties":false
                    }
                    """, true),
            new GenMcpToolDefinition("codegen_workbench_status", "查询工作台 8 阶段运行详情（含卡点 AI 建议）", """
                    {
                      "type":"object",
                      "properties":{
                        "runId":{"type":"integer","description":"工作台运行ID"}
                      },
                      "required":["runId"],
                      "additionalProperties":false
                    }
                    """, false));

    private final GenSpecService specService;
    private final GenConvergeService convergeService;
    private final GenPipelineService pipelineService;
    private final WorkbenchService workbenchService;
    private final GenMcpCallLogMapper logMapper;
    private final ObjectMapper objectMapper;

    public GenMcpServiceImpl(GenSpecService specService, GenConvergeService convergeService,
                             GenPipelineService pipelineService, WorkbenchService workbenchService,
                             GenMcpCallLogMapper logMapper, ObjectMapper objectMapper) {
        this.specService = specService;
        this.convergeService = convergeService;
        this.pipelineService = pipelineService;
        this.workbenchService = workbenchService;
        this.logMapper = logMapper;
        this.objectMapper = objectMapper;
    }

    @Override
    public List<GenMcpToolDefinition> tools() {
        return TOOLS;
    }

    @Override
    public Object call(String toolName, Map<String, Object> arguments) {
        long started = System.nanoTime();
        try {
            Object result = route(toolName, arguments);
            audit(toolName, arguments, "SUCCESS", truncate(toJson(result), 2000), null, started);
            return result;
        } catch (RuntimeException e) {
            audit(toolName, arguments, "FAILED", null, truncate(e.getMessage(), 2000), started);
            throw e;
        }
    }

    private Object route(String toolName, Map<String, Object> arguments) {
        validateArguments(toolName, arguments);
        return switch (toolName) {
            case "codegen_spec_save" -> saveSpec(arguments);
            case "codegen_spec_confirm" -> {
                requireConfirmation(arguments);
                yield specService.confirm(longArg(arguments, "artifactId"));
            }
            case "codegen_converge_run" -> {
                requireConfirmation(arguments);
                yield convergeService.run(longArg(arguments, "projectId"));
            }
            case "codegen_pipeline_run" -> {
                requireConfirmation(arguments);
                yield pipelineService.run(longArg(arguments, "pipelineId"));
            }
            case "codegen_pipeline_status" -> pipelineService.detail(longArg(arguments, "pipelineId"));
            // V9.37: 工作台 8 阶段编排
            case "codegen_workbench_run" -> {
                requireConfirmation(arguments);
                yield runWorkbench(arguments);
            }
            case "codegen_workbench_status" -> workbenchService.runDetail(longArg(arguments, "runId"));
            default -> throw new UnsupportedOperationException("MCP 工具尚未实现: " + toolName);
        };
    }

    /** V9.37: 工作台编排 —— 启动并自动推进，遇 GUARDRAIL/GATE 卡点时根据参数自动批准 */
    private RunDetailVO runWorkbench(Map<String, Object> arguments) {
        Long runId = longArg(arguments, "runId");
        boolean autoGuardrail = !Boolean.FALSE.equals(arguments.get("confirmGuardrail")); // 默认 true
        boolean autoGate = !Boolean.FALSE.equals(arguments.get("confirmGate")); // 默认 true

        RunDetailVO detail = workbenchService.runDetail(runId);
        String status = detail.getStatus();

        // INIT 态先 start
        if ("INIT".equals(status)) {
            detail = workbenchService.start(runId);
        }

        // 循环处理卡点：GUARDRAIL → GATE → SIGN
        int safetyIterations = 0;
        while (safetyIterations++ < 10) {
            detail = workbenchService.runDetail(runId);
            String curStatus = detail.getStatus();
            if ("SUCCESS".equals(curStatus) || "FAILED".equals(curStatus) || "STOPPED".equals(curStatus)) {
                break;
            }
            if ("WAIT_GUARD".equals(curStatus)) {
                if (autoGuardrail) {
                    // 尝试从 stage 获取 AI 建议作为 remark
                    String remark = extractStageSuggestion(detail, "GUARDRAIL");
                    detail = workbenchService.confirmGuardrail(runId, remark);
                    continue;
                }
                break; // 等待人工
            }
            if ("WAIT_GATE".equals(curStatus)) {
                if (autoGate) {
                    WorkbenchDTO.GateApproveDTO gateDto = new WorkbenchDTO.GateApproveDTO();
                    gateDto.setAction("APPROVE");
                    gateDto.setRemark("MCP 自动放行（AI 建议供人工复核）");
                    detail = workbenchService.approveGate(runId, gateDto);
                    continue;
                }
                break; // 等待人工
            }
            if ("WAIT_SIGN".equals(curStatus)) {
                break; // SIGN 卡点保留人工确认
            }
            if ("RUNNING".equals(curStatus) || curStatus == null) {
                break; // 异步执行中，MCP 调用方稍后再查
            }
        }
        return workbenchService.runDetail(runId);
    }

    private String extractStageSuggestion(RunDetailVO detail, String stageKey) {
        if (detail.getStages() == null) return "AI 辅助建议自动采纳";
        return detail.getStages().stream()
                .filter(s -> stageKey.equals(s.getStageKey()))
                .map(s -> s.getSuggestion() != null ? s.getSuggestion() : "")
                .findFirst().orElse("AI 辅助建议自动采纳");
    }

    private GenSpecArtifact saveSpec(Map<String, Object> arguments) {
        requireConfirmation(arguments);
        GenSpecArtifact artifact = new GenSpecArtifact();
        artifact.setProjectId(longArg(arguments, "projectId"));
        artifact.setArtifactType((String) arguments.get("artifactType"));
        artifact.setTitle((String) arguments.get("title"));
        artifact.setYamlMeta((String) arguments.get("yamlMeta"));
        artifact.setContentMd((String) arguments.get("contentMd"));
        artifact.setStructuredJson((String) arguments.get("structuredJson"));
        return specService.save(artifact);
    }

    private void audit(String toolName, Map<String, Object> arguments, String status,
                       String resultSummary, String errorMessage, long started) {
        GenMcpCallLog log = new GenMcpCallLog();
        log.setToolName(toolName);
        log.setArgumentsJson(toJson(arguments));
        log.setStatus(status);
        log.setResultSummary(resultSummary);
        log.setErrorMessage(errorMessage);
        log.setDurationMs(TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started));
        logMapper.insert(log);
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            return String.valueOf(value);
        }
    }

    private String truncate(String value, int maxLength) {
        if (value == null || value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength);
    }

    private void requireConfirmation(Map<String, Object> arguments) {
        if (!Boolean.TRUE.equals(arguments.get("confirmed"))) {
            throw new BusinessException(400, "写操作必须显式传入 confirmed=true");
        }
    }

    /**
     * 审查 C-8：让实现真正遵守工具 schema 的 required / additionalProperties / 基础类型，
     * 避免缺参或非数字参数触发 NPE→500。schema 是工具目录常量，按名称解析而非另写一份规则。
     */
    private void validateArguments(String toolName, Map<String, Object> arguments) {
        GenMcpToolDefinition def = TOOLS.stream().filter(t -> t.name().equals(toolName)).findFirst().orElse(null);
        if (def == null) {
            return; // 未知工具由 route 的 default 分支报 400/404
        }
        if (arguments == null) {
            throw new BusinessException(400, "缺少参数对象");
        }
        try {
            JsonNode schema = objectMapper.readTree(def.inputSchema());
            JsonNode props = schema.path("properties");
            for (Map.Entry<String, Object> entry : arguments.entrySet()) {
                String key = entry.getKey();
                if (!props.has(key)) {
                    throw new BusinessException(400, "不支持的参数: " + key);
                }
                Object value = entry.getValue();
                if (value == null) {
                    continue;
                }
                String type = props.get(key).path("type").asText();
                switch (type) {
                    case "integer" -> {
                        if (!(value instanceof Number n) || n.doubleValue() != n.longValue()) {
                            throw new BusinessException(400, "参数 " + key + " 必须为整数");
                        }
                    }
                    case "boolean" -> {
                        if (!(value instanceof Boolean)) {
                            throw new BusinessException(400, "参数 " + key + " 必须为布尔值");
                        }
                    }
                    case "string" -> {
                        if (!(value instanceof String)) {
                            throw new BusinessException(400, "参数 " + key + " 必须为字符串");
                        }
                    }
                    default -> { /* 其他类型沿用原有处理 */ }
                }
            }
            for (JsonNode required : schema.path("required")) {
                String key = required.asText();
                if (!arguments.containsKey(key) || arguments.get(key) == null) {
                    throw new BusinessException(400, "缺少必填参数: " + key);
                }
            }
        } catch (JsonProcessingException e) {
            throw new BusinessException(500, "MCP 工具 schema 解析失败: " + toolName);
        }
    }

    private Long longArg(Map<String, Object> arguments, String name) {
        Object value = arguments == null ? null : arguments.get(name);
        if (!(value instanceof Number n)) {
            throw new BusinessException(400, "缺少或非法数值参数: " + name);
        }
        return n.longValue();
    }
}
