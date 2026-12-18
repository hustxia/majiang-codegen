package com.codegen.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.codegen.common.exception.BusinessException;
import com.codegen.dto.McpConfirmPageDTO;
import com.codegen.dto.McpGuardDTO;
import com.codegen.dto.McpPolicySaveDTO;
import com.codegen.entity.GenMcpConfirm;
import com.codegen.entity.GenMcpToolPolicy;
import com.codegen.mapper.GenMcpConfirmMapper;
import com.codegen.mapper.GenMcpToolPolicyMapper;
import com.codegen.service.GenMcpGovernanceService;
import com.codegen.vo.McpGuardResultVO;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * V10.2 MCP 权限治理实现：策略分级 / 白名单 / 4 类高危人工确认闭环。
 * fail-closed：未知工具、白名单外一律 deny。
 */
@Service
public class GenMcpGovernanceServiceImpl implements GenMcpGovernanceService {

    @Autowired
    private GenMcpToolPolicyMapper policyMapper;

    @Autowired
    private GenMcpConfirmMapper confirmMapper;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public List<GenMcpToolPolicy> policies() {
        return policyMapper.selectList(new LambdaQueryWrapper<GenMcpToolPolicy>()
                .eq(GenMcpToolPolicy::getDeleted, 0)
                .orderByAsc(GenMcpToolPolicy::getId));
    }

    @Override
    public GenMcpToolPolicy savePolicy(McpPolicySaveDTO dto) {
        if (!StringUtils.hasText(dto.getToolName())) {
            throw new BusinessException(400, "工具名不能为空");
        }
        GenMcpToolPolicy exist = policyMapper.selectOne(new LambdaQueryWrapper<GenMcpToolPolicy>()
                .eq(GenMcpToolPolicy::getToolName, dto.getToolName())
                .eq(GenMcpToolPolicy::getDeleted, 0)
                .last("limit 1"));
        GenMcpToolPolicy p = exist == null ? new GenMcpToolPolicy() : exist;
        p.setToolName(dto.getToolName());
        p.setDisplayName(dto.getDisplayName());
        p.setRiskLevel(StringUtils.hasText(dto.getRiskLevel()) ? dto.getRiskLevel() : "READ");
        p.setWhitelistEnabled(dto.getWhitelistEnabled() == null ? 1 : dto.getWhitelistEnabled());
        p.setNeedConfirm(dto.getNeedConfirm() == null ? 0 : dto.getNeedConfirm());
        p.setDangerTypes(dto.getDangerTypes());
        p.setRemark(dto.getRemark());
        if (exist == null) {
            policyMapper.insert(p);
        } else {
            policyMapper.updateById(p);
        }
        return p;
    }

    @Override
    public McpGuardResultVO guard(McpGuardDTO dto) {
        String toolName = dto == null ? null : dto.getToolName();
        if (!StringUtils.hasText(toolName)) {
            return McpGuardResultVO.deny("工具名为空，拒绝调用");
        }
        GenMcpToolPolicy p = policyMapper.selectOne(new LambdaQueryWrapper<GenMcpToolPolicy>()
                .eq(GenMcpToolPolicy::getToolName, toolName)
                .eq(GenMcpToolPolicy::getDeleted, 0)
                .last("limit 1"));
        // fail-closed：未注册策略一律拒绝
        if (p == null) {
            return McpGuardResultVO.deny("工具未注册安全策略：" + toolName);
        }
        // 白名单外拒绝
        if (p.getWhitelistEnabled() == null || p.getWhitelistEnabled() == 0) {
            return McpGuardResultVO.deny("工具不在白名单：" + toolName);
        }
        String risk = p.getRiskLevel();
        // 需确认的工具：未带 confirmed=true 时生成确认单并要求确认
        boolean needConfirm = p.getNeedConfirm() != null && p.getNeedConfirm() == 1;
        if (needConfirm) {
            boolean confirmed = dto.getArguments() != null
                    && Boolean.TRUE.equals(dto.getArguments().get("confirmed"));
            if (!confirmed) {
                String dangerType = firstDangerType(p.getDangerTypes());
                GenMcpConfirm c = new GenMcpConfirm();
                c.setToolName(toolName);
                c.setRiskLevel(risk);
                c.setDangerType(dangerType);
                c.setArgumentsJson(toJson(dto.getArguments()));
                c.setReason("高危动作（" + (dangerType == null ? "敏感操作" : dangerType) + "）须人工确认后方可执行");
                c.setStatus("REQUESTED");
                c.setRequestedBy("api");
                confirmMapper.insert(c);
                return McpGuardResultVO.needConfirm(c.getReason(), dangerType, risk, String.valueOf(c.getId()));
            }
        }
        return McpGuardResultVO.allow("策略校验通过", risk);
    }

    @Override
    public Page<GenMcpConfirm> confirmPage(McpConfirmPageDTO dto) {
        LambdaQueryWrapper<GenMcpConfirm> w = new LambdaQueryWrapper<>();
        w.eq(GenMcpConfirm::getDeleted, 0);
        w.eq(StringUtils.hasText(dto.getStatus()), GenMcpConfirm::getStatus, dto.getStatus());
        w.eq(StringUtils.hasText(dto.getToolName()), GenMcpConfirm::getToolName, dto.getToolName());
        w.orderByDesc(GenMcpConfirm::getId);
        return confirmMapper.selectPage(new Page<>(dto.getPageNum(), dto.getPageSize()), w);
    }

    @Override
    public GenMcpConfirm decide(Long id, String decision, String operator) {
        GenMcpConfirm c = confirmMapper.selectById(id);
        if (c == null) {
            throw new BusinessException(400, "确认单不存在");
        }
        // 幂等：已决的单直接返回，不重复写
        if (!"REQUESTED".equals(c.getStatus())) {
            return c;
        }
        if (!"APPROVED".equals(decision) && !"REJECTED".equals(decision)) {
            throw new BusinessException(400, "决策须为 APPROVED 或 REJECTED");
        }
        c.setStatus(decision);
        c.setConfirmedBy(operator);
        c.setConfirmTime(LocalDateTime.now());
        c.setUpdateBy(0L);
        confirmMapper.updateById(c);
        return c;
    }

    private String firstDangerType(String dangerTypes) {
        if (!StringUtils.hasText(dangerTypes)) {
            return null;
        }
        return dangerTypes.split(",")[0].trim();
    }

    private String toJson(Object obj) {
        if (obj == null) {
            return "{}";
        }
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            return "{}";
        }
    }
}
