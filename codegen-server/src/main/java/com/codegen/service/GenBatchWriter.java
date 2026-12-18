package com.codegen.service;

import com.codegen.config.BatchProperties;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * V9.33 生成侧能力包注入器：三态 OFF / MOCK / ON。
 *
 * <p>OFF（默认）不产出任何文件——现有生成流程不引用本服务，产物逐字节零 diff；
 * MOCK 只渲染不写盘；ON 才把 batch 模板写进目标目录。
 */
@Service
public class GenBatchWriter {

    private static final List<String> TEMPLATES = List.of(
            "batchSupport.ftl", "batchController.ftl", "batchImportPage.ftl");

    private static final Map<String, String> TARGETS = Map.of(
            "batchSupport.ftl", "src/main/java/{pkg}/support/{Cls}BatchSupport.java",
            "batchController.ftl", "src/main/java/{pkg}/controller/{Cls}BatchController.java",
            "batchImportPage.ftl", "src/views/{mod}/batch-import.vue");

    private final BatchProperties props;

    public GenBatchWriter(BatchProperties props) {
        this.props = props;
    }

    /** 模板是否参与默认生成：本能力包不改默认模板表，恒为 false，保证 OFF 零 diff */
    public boolean participatesInDefaultGeneration() {
        return false;
    }

    public Map<String, String> render() {
        Map<String, String> ctx = Map.of(
                "packageName", props.getPackageName(),
                "className", props.getClassName(),
                "moduleName", props.getModuleName(),
                "tableComment", props.getTableComment());
        Map<String, String> out = new LinkedHashMap<>();
        for (String tpl : TEMPLATES) {
            String target = TARGETS.get(tpl)
                    .replace("{pkg}", props.getPackageName().replace('.', '/'))
                    .replace("{Cls}", props.getClassName())
                    .replace("{mod}", props.getModuleName());
            out.put(target, renderTemplate(tpl, ctx));
        }
        return out;
    }

    public List<String> previewPaths() {
        return List.copyOf(render().keySet());
    }

    /** @return 实际写出的相对路径；OFF/MOCK 返回空列表 */
    public List<String> write(Path targetDir) throws Exception {
        if (!"ON".equalsIgnoreCase(props.getEnabled())) {
            return List.of();
        }
        Path root = targetDir.toAbsolutePath().normalize();
        if (!Files.isDirectory(root)) {
            throw new IllegalArgumentException("目标目录不存在：" + targetDir);
        }
        List<String> written = new java.util.ArrayList<>();
        for (Map.Entry<String, String> e : render().entrySet()) {
            Path file = root.resolve(e.getKey()).normalize();
            if (!file.startsWith(root)) {
                throw new IllegalArgumentException("非法目标路径：" + e.getKey());
            }
            Files.createDirectories(file.getParent());
            Files.writeString(file, e.getValue(), StandardCharsets.UTF_8);
            written.add(e.getKey());
        }
        return written;
    }

    private String renderTemplate(String name, Map<String, String> ctx) {
        try (InputStream in = new ClassPathResource("gen-templates/" + name).getInputStream()) {
            String text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            for (Map.Entry<String, String> e : ctx.entrySet()) {
                text = text.replace("${" + e.getKey() + "}", e.getValue());
            }
            return text;
        } catch (Exception e) {
            throw new IllegalStateException("读取批量模板失败：" + name, e);
        }
    }
}
