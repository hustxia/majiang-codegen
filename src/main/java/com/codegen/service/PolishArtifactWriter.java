package com.codegen.service;

import com.codegen.common.exception.BusinessException;
import com.codegen.config.GenOutputProperties;
import com.codegen.entity.GenPolishCandidate;
import com.codegen.entity.GenTable;
import com.codegen.entity.GenTableColumn;
import com.codegen.entity.SysProject;
import com.codegen.mapper.GenTableMapper;
import com.codegen.mapper.SysProjectMapper;
import com.codegen.support.GenPathResolver;
import com.codegen.vo.DictDetectItemVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * V9.28 后处理「三处同步」真实写盘（V4.30 M2.3，本期打通）。
 *
 * <p>历史边界：MVP 版 apply() 只写 gen_table_column，backendOk/frontendOk/dictOk 三个标志
 * 硬编码 true。本组件把三处落盘补齐：
 * <ol>
 *   <li>数据字典表：sys_dict_type + sys_dict_data，幂等 upsert（语义同 DictDetectServiceImpl.upsertDictType，
 *       按 dict_code / dict_value 判重，不覆盖用户改过的标签）；</li>
 *   <li>后端枚举类：{backendRoot}/{backendBase}/enums/{PascalCase}Enum.java；</li>
 *   <li>前端字典 JSON：{frontendRoot}/{frontendPath}/src/dict/{dictCode}.json。</li>
 * </ol>
 *
 * <p>四条铁律：
 * <ul>
 *   <li>路径只走 {@link GenPathResolver}，本类不自己拼「表级→系统→模块→全局」回落；</li>
 *   <li>选项只从 {@link DictDetectService#detect(Long)} 取（单一实现），不重复解析 enum/comment；</li>
 *   <li>写盘越界校验（目标必须在 root 之下），沿用 GenScaffoldServiceImpl.safeTarget 的算法；</li>
 *   <li>任一步失败，补偿删除本次已写文件；字典表 upsert 幂等，重试收敛，不留半同步状态。</li>
 * </ul>
 */
@Component
public class PolishArtifactWriter {

    private static final Logger log = LoggerFactory.getLogger(PolishArtifactWriter.class);

    @Autowired private JdbcTemplate jdbcTemplate;
    @Autowired private DictDetectService dictDetectService;
    @Autowired private GenOutputProperties outputProperties;
    @Autowired private GenTableMapper tableMapper;
    @Autowired private SysProjectMapper projectMapper;

    /** 三处写入结果；error 非空表示至少一处失败 */
    public static class WriteResult {
        private boolean dictOk;
        private boolean backendOk;
        private boolean frontendOk;
        private String error = "";

        public boolean allOk() {
            return dictOk && backendOk && frontendOk;
        }

        public boolean isDictOk() { return dictOk; }
        public void setDictOk(boolean dictOk) { this.dictOk = dictOk; }
        public boolean isBackendOk() { return backendOk; }
        public void setBackendOk(boolean backendOk) { this.backendOk = backendOk; }
        public boolean isFrontendOk() { return frontendOk; }
        public void setFrontendOk(boolean frontendOk) { this.frontendOk = frontendOk; }
        public String getError() { return error; }
        public void setError(String error) { this.error = error == null ? "" : error; }
    }

    /**
     * 真实写一个候选的三处。内部捕获异常、返回标志，不向外抛出，便于 apply 统一留痕。
     *
     * @param c   候选（dictCode 在 candidate 字段；REF 候选直接返回三 true，无字典产物）
     * @param col 目标列（由调用方查好传入，避免重复查询；提供 tableId 给 detect/路径解析）
     */
    public WriteResult write(GenPolishCandidate c, GenTableColumn col) {
        // 关联型候选：没有枚举/字典产物，唯一需要的落库是 gen_table_column.ref_table（调用方已写）。
        // 三处标志置 true 表示「本候选无需字典产物，同步已完成」，非伪造的枚举写盘结果。
        if (GenPolishCandidate.KIND_REF.equals(c.getTargetKind())) {
            WriteResult ref = new WriteResult();
            ref.setBackendOk(true);
            ref.setFrontendOk(true);
            ref.setDictOk(true);
            return ref;
        }

        WriteResult r = new WriteResult();
        List<Path> writtenFiles = new ArrayList<>();
        try {
            GenTable table = col != null && col.getTableId() != null
                    ? tableMapper.selectById(col.getTableId()) : null;
            SysProject project = projectMapper.selectById(c.getProjectId());

            String dictCode = c.getCandidate();
            if (!StringUtils.hasText(dictCode)) {
                throw new BusinessException(400, "字典编码为空，无法同步");
            }
            DictDetectItemVO item = resolveDetectItem(c, col);
            String dictName = dictNameOf(item, col, dictCode);
            List<DictDetectItemVO.Option> options = optionsOf(item, dictCode);

            // 1) 后端枚举类（先写文件，失败则还没碰字典表）
            Path enumPath = enumTarget(table, project, c);
            String pkg = GenPathResolver.packageName(table, project, outputProperties);
            writeUtf8(enumPath, renderEnum(pkg, enumClassName(dictCode), dictCode, dictName, options));
            writtenFiles.add(enumPath);
            r.setBackendOk(true);

            // 2) 前端字典 JSON
            Path jsonPath = jsonTarget(table, project, dictCode);
            writeUtf8(jsonPath, renderJson(options));
            writtenFiles.add(jsonPath);
            r.setFrontendOk(true);

            // 3) 数据字典表（幂等 upsert；放最后，失败时前面两个文件会被补偿删除）
            upsertDict(dictCode, dictName, options);
            r.setDictOk(true);
        } catch (Exception e) {
            rollbackFiles(writtenFiles);
            r.setError(String.valueOf(e.getMessage()));
            log.warn("后处理三处写盘失败 candidate={} err={}", c.getId(), r.getError());
        }
        return r;
    }

    /** 找到候选对应的识别项：先按 dictCode，再按列名（手动纠正后 dictCode 可能已被改） */
    private DictDetectItemVO resolveDetectItem(GenPolishCandidate c, GenTableColumn col) {
        if (col == null || col.getTableId() == null) {
            return null;
        }
        List<DictDetectItemVO> items = dictDetectService.detect(col.getTableId());
        if (items == null || items.isEmpty()) {
            return null;
        }
        for (DictDetectItemVO it : items) {
            if (c.getCandidate() != null && c.getCandidate().equals(it.getDictCode())) {
                return it;
            }
        }
        for (DictDetectItemVO it : items) {
            if (c.getColumnName() != null && c.getColumnName().equalsIgnoreCase(it.getColumnName())) {
                return it;
            }
        }
        return null;
    }

    /** 选项来源：识别结果 → 库里已有字典数据 → 三条示例值（需求边界：字典未建时自动建三条示例值） */
    private List<DictDetectItemVO.Option> optionsOf(DictDetectItemVO item, String dictCode) {
        if (item != null && item.getOptions() != null && !item.getOptions().isEmpty()) {
            return item.getOptions();
        }
        List<DictDetectItemVO.Option> existing = loadExistingOptions(dictCode);
        if (!existing.isEmpty()) {
            return existing;
        }
        List<DictDetectItemVO.Option> sample = new ArrayList<>();
        sample.add(new DictDetectItemVO.Option("示例一", "1", 1));
        sample.add(new DictDetectItemVO.Option("示例二", "2", 2));
        sample.add(new DictDetectItemVO.Option("示例三", "3", 3));
        return sample;
    }

    private List<DictDetectItemVO.Option> loadExistingOptions(String dictCode) {
        try {
            return jdbcTemplate.query(
                    "SELECT dict_label, dict_value, sort_no FROM sys_dict_data WHERE dict_code = ? ORDER BY sort_no, id",
                    rs -> {
                        List<DictDetectItemVO.Option> list = new ArrayList<>();
                        while (rs.next()) {
                            list.add(new DictDetectItemVO.Option(
                                    rs.getString(1), rs.getString(2), rs.getInt(3)));
                        }
                        return list;
                    }, dictCode);
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    private String dictNameOf(DictDetectItemVO item, GenTableColumn col, String dictCode) {
        if (item != null && StringUtils.hasText(item.getDictName())) {
            return item.getDictName();
        }
        if (col != null && StringUtils.hasText(col.getColumnComment())) {
            return col.getColumnComment().trim();
        }
        return dictCode;
    }

    // ------------------------------------------------------------------ 路径

    private Path enumTarget(GenTable table, SysProject project, GenPolishCandidate c) {
        String root = GenPathResolver.backendRoot(table, project, outputProperties);
        String base = GenPathResolver.backendBase(table, project, outputProperties);
        if (!StringUtils.hasText(root)) {
            root = Paths.get(System.getProperty("java.io.tmpdir"), "codegen-polish-target").toString();
        }
        String rel = base.replace('\\', '/').replaceAll("^/+", "")
                + "/enums/" + enumClassName(c.getCandidate()) + ".java";
        return safeTarget(Paths.get(root), rel);
    }

    private Path jsonTarget(GenTable table, SysProject project, String dictCode) {
        String root = GenPathResolver.frontendRoot(table, project, outputProperties);
        String fp = GenPathResolver.frontendPath(table, project, outputProperties);
        if (!StringUtils.hasText(root)) {
            root = Paths.get(System.getProperty("java.io.tmpdir"), "codegen-polish-target").toString();
        }
        String rel = (StringUtils.hasText(fp) ? fp.replace('\\', '/').replaceAll("^/+", "") + "/" : "")
                + "src/dict/" + dictCode + ".json";
        return safeTarget(Paths.get(root), rel);
    }

    /** 与 GenScaffoldServiceImpl.safeTarget 同算法：目标必须落在 root 之下 */
    private static Path safeTarget(Path root, String relPath) {
        Path base = root.toAbsolutePath().normalize();
        Path target = base.resolve(relPath).normalize();
        if (!target.startsWith(base)) {
            throw new BusinessException(400, "非法生成路径（越界）：" + relPath);
        }
        return target;
    }

    private static void writeUtf8(Path target, String content) throws IOException {
        if (target.getParent() != null) {
            Files.createDirectories(target.getParent());
        }
        Files.writeString(target, content, StandardCharsets.UTF_8);
    }

    private static void rollbackFiles(List<Path> written) {
        for (Path p : written) {
            try {
                Files.deleteIfExists(p);
            } catch (IOException ignored) {
                log.debug("补偿删除失败：{}", p);
            }
        }
    }

    // ------------------------------------------------------------------ 内容渲染（纯函数，可单测）

    /** 字典编码 → 枚举类名：cm_cm_event_event_type → CmCmEventEventTypeEnum */
    static String enumClassName(String dictCode) {
        String name = pascalCase(dictCode);
        return (name.isEmpty() ? "Polish" : name) + "Enum";
    }

    static String pascalCase(String s) {
        if (s == null) {
            return "";
        }
        String[] parts = s.replaceAll("[^A-Za-z0-9]+", " ").trim().split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (String part : parts) {
            if (part.isEmpty()) {
                continue;
            }
            sb.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        if (sb.length() > 0 && Character.isDigit(sb.charAt(0))) {
            sb.insert(0, '_');
        }
        return sb.toString();
    }

    /** 枚举常量名：值转合法 Java 标识符加序号后缀，保证唯一且稳定 */
    static String enumConstName(String value, int index) {
        String s = (value == null ? "" : value).replaceAll("[^A-Za-z0-9_]", "_");
        if (s.isEmpty() || Character.isDigit(s.charAt(0))) {
            s = "V_" + s;
        }
        return s.toUpperCase(Locale.ROOT) + "_" + index;
    }

    static String renderEnum(String pkg, String className, String dictCode, String dictName,
                             List<DictDetectItemVO.Option> options) {
        StringBuilder sb = new StringBuilder();
        sb.append("package ").append(pkg).append(".enums;\n\n");
        sb.append("/**\n * ").append(dictName).append(" 枚举（码匠代码生成器后处理引擎生成）。\n")
          .append(" * 字典编码：").append(dictCode).append("\n")
          .append(" * 自动生成，请勿手工修改；重新应用同步会覆盖本文件。\n */\n");
        sb.append("public enum ").append(className).append(" {\n");
        for (int i = 0; i < options.size(); i++) {
            DictDetectItemVO.Option o = options.get(i);
            sb.append("    ").append(enumConstName(o.getValue(), i))
              .append("(\"").append(escapeJava(o.getValue())).append("\", \"")
              .append(escapeJava(o.getLabel())).append("\")")
              .append(i < options.size() - 1 ? "," : ";").append("\n");
        }
        if (options.isEmpty()) {
            sb.setLength(sb.length() - 1);
            sb.append(";\n");
        }
        sb.append("\n    private final String value;\n");
        sb.append("    private final String label;\n\n");
        sb.append("    ").append(className).append("(String value, String label) {\n")
          .append("        this.value = value;\n")
          .append("        this.label = label;\n")
          .append("    }\n\n");
        sb.append("    public String getValue() { return value; }\n\n");
        sb.append("    public String getLabel() { return label; }\n\n");
        sb.append("    public static ").append(className).append(" of(String value) {\n")
          .append("        for (").append(className).append(" e : values()) {\n")
          .append("            if (e.value != null && e.value.equals(value)) { return e; }\n")
          .append("        }\n")
          .append("        return null;\n")
          .append("    }\n");
        sb.append("}\n");
        return sb.toString();
    }

    static String renderJson(List<DictDetectItemVO.Option> options) {
        StringBuilder sb = new StringBuilder("[\n");
        for (int i = 0; i < options.size(); i++) {
            DictDetectItemVO.Option o = options.get(i);
            sb.append("  { \"value\": \"").append(escapeJava(o.getValue()))
              .append("\", \"label\": \"").append(escapeJava(o.getLabel()))
              .append("\", \"sort\": ").append(o.getSortNo() == null ? i : o.getSortNo())
              .append(" }").append(i < options.size() - 1 ? "," : "").append("\n");
        }
        sb.append("]\n");
        return sb.toString();
    }

    /** 转义反斜杠、双引号、换行/回车/制表，避免生成物语法破损 */
    private static String escapeJava(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }

    // ------------------------------------------------------------------ 数据字典表

    /** 建/复活字典类型 + 按 value 判重插选项，语义同 DictDetectServiceImpl */
    private void upsertDict(String dictCode, String dictName, List<DictDetectItemVO.Option> options) {
        List<Long> typeIds = jdbcTemplate.queryForList(
                "SELECT id FROM sys_dict_type WHERE dict_code = ?", Long.class, dictCode);
        if (typeIds.isEmpty()) {
            jdbcTemplate.update(
                    "INSERT INTO sys_dict_type(dict_code, dict_name, status, deleted) VALUES(?, ?, 1, 0)",
                    dictCode, dictName);
        } else {
            jdbcTemplate.update("UPDATE sys_dict_type SET dict_name = ?, deleted = 0 WHERE id = ?",
                    dictName, typeIds.get(0));
        }
        for (DictDetectItemVO.Option opt : options) {
            List<Long> hit = jdbcTemplate.queryForList(
                    "SELECT id FROM sys_dict_data WHERE dict_code = ? AND dict_value = ?",
                    Long.class, dictCode, opt.getValue());
            int sort = opt.getSortNo() == null ? 0 : opt.getSortNo();
            if (hit.isEmpty()) {
                jdbcTemplate.update(
                        "INSERT INTO sys_dict_data(dict_code, dict_label, dict_value, sort_no, status) "
                                + "VALUES(?, ?, ?, ?, 1)",
                        dictCode, opt.getLabel(), opt.getValue(), sort);
            } else {
                jdbcTemplate.update("UPDATE sys_dict_data SET sort_no = ? WHERE id = ?", sort, hit.get(0));
            }
        }
    }
}
