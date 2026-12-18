package com.codegen.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.codegen.dto.SpecGateSaveDTO;
import com.codegen.entity.GenSpecArtifact;
import com.codegen.entity.GenSpecGate;
import com.codegen.mapper.GenSpecArtifactMapper;
import com.codegen.mapper.GenSpecGateMapper;
import com.codegen.service.SpecGateService;
import com.codegen.vo.SpecGateStatusVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * V10.3 Spec-First 放行判定：对每个必需工件类型取「最新 CONFIRMED 版本」，
 * 全部存在才 allowed=true；未配置卡点时五类全必需（fail-closed）。
 */
@Service
public class SpecGateServiceImpl implements SpecGateService {

    private static final List<String> DEFAULT_TYPES =
            List.of("CONSTITUTION", "SPEC", "PLAN", "TABLES", "TASKS");

    @Autowired
    private GenSpecGateMapper gateMapper;

    @Autowired
    private GenSpecArtifactMapper artifactMapper;

    @Override
    public List<String> defaultTypes() {
        return DEFAULT_TYPES;
    }

    @Override
    public GenSpecGate config(Long projectId) {
        GenSpecGate g = gateMapper.selectOne(new LambdaQueryWrapper<GenSpecGate>()
                .eq(GenSpecGate::getProjectId, projectId)
                .eq(GenSpecGate::getDeleted, 0)
                .last("limit 1"));
        return g;
    }

    @Override
    public GenSpecGate saveConfig(SpecGateSaveDTO dto) {
        if (dto.getProjectId() == null) {
            throw new IllegalArgumentException("projectId 不能为空");
        }
        GenSpecGate exist = config(dto.getProjectId());
        GenSpecGate g = exist == null ? new GenSpecGate() : exist;
        g.setProjectId(dto.getProjectId());
        g.setRequiredTypes(StringUtils.hasText(dto.getRequiredTypes())
                ? dto.getRequiredTypes() : String.join(",", DEFAULT_TYPES));
        g.setGateEnabled(dto.getGateEnabled() == null ? 1 : dto.getGateEnabled());
        g.setRemark(dto.getRemark());
        if (exist == null) {
            gateMapper.insert(g);
        } else {
            gateMapper.updateById(g);
        }
        return g;
    }

    @Override
    public SpecGateStatusVO status(Long projectId) {
        SpecGateStatusVO vo = new SpecGateStatusVO();
        vo.setProjectId(projectId);
        GenSpecGate g = config(projectId);
        boolean enabled = g == null || g.getGateEnabled() == null || g.getGateEnabled() == 1;
        vo.setGateEnabled(enabled);

        List<String> required = new ArrayList<>();
        if (g == null || !StringUtils.hasText(g.getRequiredTypes())) {
            required.addAll(DEFAULT_TYPES);
        } else {
            Arrays.stream(g.getRequiredTypes().split(","))
                    .map(String::trim).filter(StringUtils::hasText).forEach(required::add);
        }
        vo.setRequiredTypes(required);

        // 拉该项目全部工件，按类型分组
        List<GenSpecArtifact> all = artifactMapper.selectList(new LambdaQueryWrapper<GenSpecArtifact>()
                .eq(GenSpecArtifact::getProjectId, projectId)
                .eq(GenSpecArtifact::getDeleted, 0));
        Map<String, List<GenSpecArtifact>> byType = new LinkedHashMap<>();
        for (GenSpecArtifact a : all) {
            byType.computeIfAbsent(a.getArtifactType(), k -> new ArrayList<>()).add(a);
        }

        Map<String, Object> summary = new LinkedHashMap<>();
        List<String> blocking = new ArrayList<>();
        for (String type : required) {
            List<GenSpecArtifact> list = byType.getOrDefault(type, new ArrayList<>());
            // 最新整体版本
            GenSpecArtifact latest = list.stream()
                    .max((a, b) -> Integer.compare(a.getVersion() == null ? 0 : a.getVersion(),
                            b.getVersion() == null ? 0 : b.getVersion())).orElse(null);
            // 最新 CONFIRMED 版本（关键：不看 DRAFT 是否更新）
            GenSpecArtifact confirmed = list.stream()
                    .filter(a -> "CONFIRMED".equals(a.getStatus()))
                    .max((a, b) -> Integer.compare(a.getVersion() == null ? 0 : a.getVersion(),
                            b.getVersion() == null ? 0 : b.getVersion())).orElse(null);
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("latestVersion", latest == null ? null : latest.getVersion());
            item.put("latestStatus", latest == null ? "NONE" : latest.getStatus());
            item.put("confirmedVersion", confirmed == null ? null : confirmed.getVersion());
            item.put("confirmed", confirmed != null);
            summary.put(type, item);
            if (confirmed == null) {
                blocking.add(type);
            }
        }
        vo.setArtifacts(summary);
        vo.setBlocking(blocking);
        boolean allowed = enabled && blocking.isEmpty();
        vo.setAllowed(allowed);
        vo.setReason(allowed ? "所有必需工件已 CONFIRMED，允许进入生成"
                : (enabled ? "必需工件未全部确认：" + String.join(",", blocking) : "卡点已关闭，跳过校验"));
        return vo;
    }

    @Override
    public SpecGateStatusVO check(Long projectId) {
        return status(projectId);
    }
}
