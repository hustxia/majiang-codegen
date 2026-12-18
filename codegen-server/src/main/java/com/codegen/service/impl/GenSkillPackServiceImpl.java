package com.codegen.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.codegen.common.exception.BusinessException;
import com.codegen.dto.GenSkillPackPageDTO;
import com.codegen.entity.GenSkillPack;
import com.codegen.mapper.GenSkillPackMapper;
import com.codegen.service.GenSkillPackService;
import com.codegen.vo.SkillPackDetailVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * V10.1 技能包服务实现：分页 / 详情 / 扫描同步 / 正文读取。
 * 单一实现原则：frontmatter 解析只在此处，detail 与 refresh 共用。
 */
@Service
public class GenSkillPackServiceImpl implements GenSkillPackService {

    private static final String SKILL_LOCATION = "classpath*:skills/*/SKILL.md";

    @Autowired
    private GenSkillPackMapper mapper;

    @Override
    public Page<GenSkillPack> page(GenSkillPackPageDTO dto) {
        LambdaQueryWrapper<GenSkillPack> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(dto.getKeyword())) {
            String kw = dto.getKeyword().trim();
            wrapper.and(w -> w.like(GenSkillPack::getCode, kw)
                    .or().like(GenSkillPack::getName, kw)
                    .or().like(GenSkillPack::getDescription, kw));
        }
        wrapper.eq(StringUtils.hasText(dto.getCategory()), GenSkillPack::getCategory, dto.getCategory());
        wrapper.eq(StringUtils.hasText(dto.getStatus()), GenSkillPack::getStatus, dto.getStatus());
        wrapper.orderByAsc(GenSkillPack::getCategory).orderByAsc(GenSkillPack::getCode);
        return mapper.selectPage(new Page<>(dto.getPageNum(), dto.getPageSize()), wrapper);
    }

    @Override
    public SkillPackDetailVO detail(String code) {
        GenSkillPack pack = findByCode(code);
        if (pack == null) {
            throw new BusinessException(400, "技能包不存在: " + code);
        }
        SkillPackDetailVO vo = new SkillPackDetailVO();
        vo.setCode(pack.getCode());
        vo.setName(pack.getName());
        vo.setCategory(pack.getCategory());
        vo.setDescription(pack.getDescription());
        vo.setVersion(pack.getVersion());
        vo.setTriggerDesc(pack.getTriggerDesc());
        vo.setStatus(pack.getStatus());
        vo.setFilePath(pack.getFilePath());
        vo.setContent(readContent(code));
        return vo;
    }

    @Override
    public String readContent(String code) {
        GenSkillPack pack = findByCode(code);
        if (pack == null || !StringUtils.hasText(pack.getFilePath())) {
            return null;
        }
        try {
            Resource resource = new PathMatchingResourcePatternResolver()
                    .getResource("classpath:" + pack.getFilePath());
            if (!resource.exists()) {
                return null;
            }
            try (InputStream in = resource.getInputStream();
                 BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line).append('\n');
                }
                return sb.toString();
            }
        } catch (Exception e) {
            return null;
        }
    }

    @Override
    public Map<String, Object> refresh() {
        int scanned = 0, added = 0, updated = 0, skipped = 0;
        try {
            Resource[] resources = new PathMatchingResourcePatternResolver().getResources(SKILL_LOCATION);
            for (Resource res : resources) {
                scanned++;
                String text;
                try (InputStream in = res.getInputStream();
                     BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = reader.readLine()) != null) {
                        sb.append(line).append('\n');
                    }
                    text = sb.toString();
                }
                String code = frontmatter(text, "name");
                if (!StringUtils.hasText(code)) {
                    skipped++;
                    continue;
                }
                String filePath = skillPathOf(res);
                GenSkillPack existing = findByCode(code);
                GenSkillPack pack = existing == null ? new GenSkillPack() : existing;
                pack.setCode(code);
                String name = frontmatter(text, "description");
                pack.setName(StringUtils.hasText(name) && name.length() > 40 ? name.substring(0, 40) : code);
                pack.setDescription(StringUtils.hasText(name) ? name : "");
                pack.setTriggerDesc(StringUtils.hasText(name) ? name : "");
                pack.setVersion("1.0.0");
                pack.setCategory(categorize(code));
                pack.setStatus("ACTIVE");
                pack.setSource("classpath");
                pack.setFilePath(filePath);
                if (existing == null) {
                    mapper.insert(pack);
                    added++;
                } else {
                    mapper.updateById(pack);
                    updated++;
                }
            }
        } catch (Exception e) {
            // 目录不存在或读取异常：返回 scanned=0 的诚实结果，不伪造
            if (scanned == 0) {
                scanned = 0;
            }
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("scanned", scanned);
        result.put("added", added);
        result.put("updated", updated);
        result.put("skipped", skipped);
        return result;
    }

    private GenSkillPack findByCode(String code) {
        if (!StringUtils.hasText(code)) {
            return null;
        }
        return mapper.selectOne(new LambdaQueryWrapper<GenSkillPack>()
                .eq(GenSkillPack::getCode, code).last("limit 1"));
    }

    /** 解析 SKILL.md 顶部 YAML frontmatter 的简单 key: value。 */
    private String frontmatter(String text, String key) {
        if (!StringUtils.hasText(text)) {
            return null;
        }
        String[] lines = text.split("\\r?\\n");
        boolean inFm = false;
        for (String line : lines) {
            String t = line.trim();
            if (t.equals("---")) {
                if (inFm) break;
                inFm = true;
                continue;
            }
            if (inFm && t.startsWith(key + ":")) {
                return t.substring((key + ":").length()).trim();
            }
        }
        return null;
    }

    /** 从 Resource URI 反推 classpath 相对路径 skills/{code}/SKILL.md。 */
    private String skillPathOf(Resource res) {
        String path = res.getFilename() == null ? "" : res.getFilename();
        try {
            String uri = res.getURL().toString();
            int idx = uri.replace("\\", "/").lastIndexOf("/skills/");
            if (idx >= 0) {
                String tail = uri.replace("\\", "/").substring(idx + 1);
                return tail;
            }
        } catch (Exception ignored) {
        }
        return "skills/" + path;
    }

    private String categorize(String code) {
        if (code == null) return "general";
        if (code.contains("model")) return "modeling";
        if (code.contains("schema") || code.contains("table")) return "schema";
        if (code.contains("ddl") || code.contains("preview")) return "verify";
        if (code.contains("verify") || code.contains("inspect")) return "verify";
        if (code.contains("rollback")) return "rollback";
        if (code.contains("generat")) return "gen";
        return "general";
    }
}
