package com.codegen.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.codegen.dto.GenSkillPackPageDTO;
import com.codegen.entity.GenSkillPack;
import com.codegen.vo.SkillPackDetailVO;

import java.util.Map;

/** V10.1 技能包服务。 */
public interface GenSkillPackService {

    Page<GenSkillPack> page(GenSkillPackPageDTO dto);

    SkillPackDetailVO detail(String code);

    /** 扫描 classpath:/skills/，按 SKILL.md frontmatter 幂等同步；返回 scanned/added/updated/skipped。 */
    Map<String, Object> refresh();

    /** 读取 SKILL.md 正文；不存在返回 null。 */
    String readContent(String code);
}
