package com.codegen.service;

import com.codegen.dto.PolishRuleSaveDTO;
import com.codegen.vo.PolishRuleVO;

import java.util.List;

/**
 * 后处理自定义规则（V4.30 M2.3 补齐）。
 *
 * <p>规则按项目隔离；扫描时实时查询 enabled=1，不做缓存，保证停用立即生效。
 */
public interface PolishRuleService {

    /** 新增或更新规则；保存前编译正则并校验目标配置 */
    PolishRuleVO save(PolishRuleSaveDTO dto);

    /** 启用/停用切换 */
    void toggle(Long id);

    /** 项目下的规则，按 priority DESC, id ASC 排序 */
    List<PolishRuleVO> list(Long projectId);
}
