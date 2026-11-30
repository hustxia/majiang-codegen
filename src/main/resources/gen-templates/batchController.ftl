package ${packageName}.controller;

import ${packageName}.support.${className}BatchSupport;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * ${className} 批量 API（V9.33 能力包生成，开关 gen.batch.enabled=ON 时产出）。
 *
 * POST   /api/${moduleName}/batch/create   body: List&lt;Map&lt;String,Object&gt;&gt;
 * POST   /api/${moduleName}/batch/update   body: List&lt;Map&gt;（含 id）
 * DELETE /api/${moduleName}/batch/delete   body: List&lt;String&gt;
 * GET    /api/${moduleName}/import/template
 * GET    /api/${moduleName}/import/progress?batchNo=
 *
 * 所有 Long 主键字符串化；失败明细走响应体，不塞响应头。
 */
@RestController
@RequestMapping("/api/${moduleName}")
public class ${className}BatchController {

    private final ${className}BatchSupport support;

    public ${className}BatchController(${className}BatchSupport support) {
        this.support = support;
    }

    @PostMapping("/batch/create")
    public Map<String, Object> create(@RequestBody List<Map<String, Object>> rows) {
        return support.batchExecute("CREATE", rows);
    }

    @PostMapping("/batch/update")
    public Map<String, Object> update(@RequestBody List<Map<String, Object>> rows) {
        return support.batchExecute("UPDATE", rows);
    }

    @DeleteMapping("/batch/delete")
    public Map<String, Object> delete(@RequestBody List<String> ids) {
        return support.batchExecute("DELETE", ids);
    }

    @GetMapping("/import/template")
    public String template() {
        return "id,字段1,字段2\n# 第1行表头请勿删除\n";
    }

    @GetMapping("/import/progress")
    public Map<String, Object> progress(@RequestParam String batchNo) {
        return support.progress(batchNo);
    }
}
