package com.codegen.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.codegen.common.exception.BusinessException;
import com.codegen.dto.PolishRuleSaveDTO;
import com.codegen.entity.GenPolishRule;
import com.codegen.mapper.GenPolishRuleMapper;
import com.codegen.service.PolishRuleService;
import com.codegen.vo.PolishRuleVO;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;
import java.util.stream.Collectors;

/** 后处理自定义规则实现（V4.30 M2.3 补齐）。 */
@Service
public class PolishRuleServiceImpl implements PolishRuleService {

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final Set<String> RULE_TYPES =
            Set.of(GenPolishRule.TYPE_DICT, GenPolishRule.TYPE_REF);
    private static final Set<String> MATCH_FIELDS = Set.of(
            GenPolishRule.FIELD_COLUMN_NAME,
            GenPolishRule.FIELD_COLUMN_COMMENT,
            GenPolishRule.FIELD_COLUMN_TYPE);
    private static final int MAX_PATTERN_LENGTH = 200;

    @Autowired
    private GenPolishRuleMapper ruleMapper;

    @Override
    public PolishRuleVO save(PolishRuleSaveDTO dto) {
        if (!RULE_TYPES.contains(dto.getRuleType())) {
            throw new BusinessException(400, "ruleType 只支持 DICT/REF");
        }
        if (!MATCH_FIELDS.contains(dto.getMatchField())) {
            throw new BusinessException(400, "matchField 只支持 COLUMN_NAME/COLUMN_COMMENT/COLUMN_TYPE");
        }
        validatePattern(dto.getMatchPattern());
        validateTarget(dto.getRuleType(), dto.getTargetConfig());

        GenPolishRule rule;
        if (dto.getId() != null) {
            rule = ruleMapper.selectById(dto.getId());
            if (rule == null) {
                throw new BusinessException(404, "规则不存在");
            }
        } else {
            rule = new GenPolishRule();
        }
        rule.setProjectId(dto.getProjectId());
        rule.setRuleName(dto.getRuleName());
        rule.setRuleType(dto.getRuleType());
        rule.setMatchField(dto.getMatchField());
        rule.setMatchPattern(dto.getMatchPattern());
        rule.setTargetConfig(dto.getTargetConfig());
        rule.setPriority(dto.getPriority() == null ? 0 : dto.getPriority());
        rule.setEnabled(dto.getEnabled() == null ? 1 : (dto.getEnabled() == 0 ? 0 : 1));
        if (dto.getId() != null) {
            ruleMapper.updateById(rule);
        } else {
            ruleMapper.insert(rule);
        }
        return toVO(rule);
    }

    private void validatePattern(String pattern) {
        if (!StringUtils.hasText(pattern) || pattern.length() > MAX_PATTERN_LENGTH) {
            throw new BusinessException(400, "正则长度需在 1~" + MAX_PATTERN_LENGTH + " 之间");
        }
        try {
            Pattern.compile(pattern);
        } catch (PatternSyntaxException e) {
            throw new BusinessException(400, "正则表达式不合法: " + e.getDescription());
        }
    }

    private void validateTarget(String ruleType, String targetConfig) {
        JsonNode node;
        try {
            node = JSON.readTree(targetConfig);
        } catch (Exception e) {
            throw new BusinessException(400, "targetConfig 不是合法 JSON");
        }
        String required = GenPolishRule.TYPE_DICT.equals(ruleType) ? "dictCode" : "refTable";
        if (node == null || !node.hasNonNull(required) || !StringUtils.hasText(node.get(required).asText())) {
            throw new BusinessException(400, ruleType + " 目标必须包含 " + required);
        }
    }

    @Override
    public void toggle(Long id) {
        GenPolishRule rule = ruleMapper.selectById(id);
        if (rule == null) {
            throw new BusinessException(404, "规则不存在");
        }
        rule.setEnabled(Integer.valueOf(1).equals(rule.getEnabled()) ? 0 : 1);
        ruleMapper.updateById(rule);
    }

    @Override
    public List<PolishRuleVO> list(Long projectId) {
        List<GenPolishRule> rows = ruleMapper.selectList(new LambdaQueryWrapper<GenPolishRule>()
                .eq(GenPolishRule::getProjectId, projectId)
                .orderByDesc(GenPolishRule::getPriority)
                .orderByAsc(GenPolishRule::getId));
        return rows.stream().map(this::toVO).collect(Collectors.toList());
    }

    private PolishRuleVO toVO(GenPolishRule rule) {
        PolishRuleVO vo = new PolishRuleVO();
        vo.setId(rule.getId());
        vo.setProjectId(rule.getProjectId());
        vo.setRuleName(rule.getRuleName());
        vo.setRuleType(rule.getRuleType());
        vo.setMatchField(rule.getMatchField());
        vo.setMatchPattern(rule.getMatchPattern());
        vo.setTargetConfig(rule.getTargetConfig());
        vo.setPriority(rule.getPriority());
        vo.setEnabled(rule.getEnabled());
        return vo;
    }
}
