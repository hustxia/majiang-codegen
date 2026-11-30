package com.codegen.service.impl;

import com.codegen.common.exception.BusinessException;
import com.codegen.dto.PolishRuleSaveDTO;
import com.codegen.entity.GenPolishRule;
import com.codegen.mapper.GenPolishRuleMapper;
import com.codegen.vo.PolishRuleVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * V4.30 M2.3 补齐：自定义规则保存校验、默认值、启停。
 */
@ExtendWith(MockitoExtension.class)
class PolishRuleServiceImplTest {

    @Mock private GenPolishRuleMapper ruleMapper;

    private PolishRuleServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new PolishRuleServiceImpl();
        ReflectionTestUtils.setField(service, "ruleMapper", ruleMapper);
    }

    private PolishRuleSaveDTO dictRule(String pattern, String targetConfig) {
        PolishRuleSaveDTO dto = new PolishRuleSaveDTO();
        dto.setProjectId(1L);
        dto.setRuleName("状态列规则");
        dto.setRuleType(GenPolishRule.TYPE_DICT);
        dto.setMatchField(GenPolishRule.FIELD_COLUMN_NAME);
        dto.setMatchPattern(pattern);
        dto.setTargetConfig(targetConfig);
        return dto;
    }

    @Test
    @DisplayName("save：非法正则被拒绝，且不落库")
    void saveRejectsInvalidRegex() {
        PolishRuleSaveDTO dto = dictRule("[unclosed", "{\"dictCode\":\"cm_status\"}");
        BusinessException e = assertThrows(BusinessException.class, () -> service.save(dto));
        assertTrue(e.getMessage().contains("正则"));
        verify(ruleMapper, never()).insert(any(GenPolishRule.class));
    }

    @Test
    @DisplayName("save：DICT 目标缺少 dictCode 被拒绝")
    void saveRejectsDictWithoutCode() {
        PolishRuleSaveDTO dto = dictRule("status$", "{}");
        BusinessException e = assertThrows(BusinessException.class, () -> service.save(dto));
        assertTrue(e.getMessage().contains("dictCode"));
        verify(ruleMapper, never()).insert(any(GenPolishRule.class));
    }

    @Test
    @DisplayName("save：默认 priority=0、enabled=1 并落库")
    void savePersistsDefaults() {
        PolishRuleSaveDTO dto = dictRule("status$", "{\"dictCode\":\"cm_status\"}");
        when(ruleMapper.insert(any(GenPolishRule.class))).thenReturn(1);

        PolishRuleVO vo = service.save(dto);

        assertEquals(0, vo.getPriority());
        assertEquals(1, vo.getEnabled());
        assertEquals("{\"dictCode\":\"cm_status\"}", vo.getTargetConfig());
        verify(ruleMapper, times(1)).insert(any(GenPolishRule.class));
    }

    @Test
    @DisplayName("toggle：启用切换为停用并更新")
    void toggleFlipsEnabled() {
        GenPolishRule rule = new GenPolishRule();
        rule.setId(9L);
        rule.setEnabled(1);
        when(ruleMapper.selectById(9L)).thenReturn(rule);

        service.toggle(9L);

        assertEquals(0, rule.getEnabled());
        verify(ruleMapper, times(1)).updateById(rule);
    }

    @Test
    @DisplayName("toggle：规则不存在返回 404")
    void toggleMissingThrows() {
        when(ruleMapper.selectById(9L)).thenReturn(null);
        BusinessException e = assertThrows(BusinessException.class, () -> service.toggle(9L));
        assertEquals(404, e.getCode());
    }
}
