package com.codegen.controller;

import com.codegen.common.result.Result;
import com.codegen.dto.GenSkillPackPageDTO;
import com.codegen.entity.GenSkillPack;
import com.codegen.service.GenSkillPackService;
import com.codegen.vo.SkillPackDetailVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * V10.1 Agent 技能分发层管理接口：技能包列示 / 详情 / 扫描同步。
 */
@Tag(name = "技能分发", description = "V10.1：SKILL.md 技能包列示、预览与扫描同步")
@RestController
@RequestMapping("/gen/skill")
public class GenSkillController {

    @Autowired
    private GenSkillPackService skillPackService;

    @Operation(summary = "技能包分页列表")
    @PostMapping("/page")
    public Result<?> page(@RequestBody GenSkillPackPageDTO dto) {
        return Result.ok(skillPackService.page(dto));
    }

    @Operation(summary = "技能包详情（含 SKILL.md 正文）")
    @GetMapping("/detail/{code}")
    public Result<SkillPackDetailVO> detail(@PathVariable String code) {
        return Result.ok(skillPackService.detail(code));
    }

    @Operation(summary = "扫描 classpath skills 目录并幂等同步")
    @PostMapping("/refresh")
    public Result<Map<String, Object>> refresh() {
        return Result.ok(skillPackService.refresh());
    }
}
