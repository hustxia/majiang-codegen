package com.codegen.controller;

import com.codegen.common.result.Result;
import com.codegen.dto.BatchCreateDTO;
import com.codegen.dto.BatchDeleteDTO;
import com.codegen.dto.BatchImportCommitDTO;
import com.codegen.dto.BatchImportPreviewDTO;
import com.codegen.dto.BatchPageDTO;
import com.codegen.service.BatchService;
import com.codegen.vo.BatchImportPreviewVO;
import com.codegen.vo.BatchItemVO;
import com.codegen.vo.BatchJobVO;
import com.codegen.vo.BatchOverviewVO;
import com.codegen.vo.BatchProgressVO;
import com.codegen.vo.BatchSubmitVO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** V9.33 批量操作能力包：11 个端点（错误码走 body.code） */
@RestController
@RequestMapping("/gen/batch")
public class BatchController {

    private final BatchService batchService;
    private final com.codegen.service.GenBatchWriter genBatchWriter;

    public BatchController(BatchService batchService, com.codegen.service.GenBatchWriter genBatchWriter) {
        this.batchService = batchService;
        this.genBatchWriter = genBatchWriter;
    }

    @PostMapping("/create")
    public Result<BatchSubmitVO> create(@RequestBody @Valid BatchCreateDTO dto) {
        return Result.ok(batchService.create(dto));
    }

    @PostMapping("/update")
    public Result<BatchSubmitVO> update(@RequestBody @Valid BatchCreateDTO dto) {
        return Result.ok(batchService.update(dto));
    }

    @PostMapping("/delete")
    public Result<BatchSubmitVO> delete(@RequestBody @Valid BatchDeleteDTO dto) {
        return Result.ok(batchService.delete(dto));
    }

    @PostMapping("/import/preview")
    public Result<BatchImportPreviewVO> preview(@RequestBody @Valid BatchImportPreviewDTO dto) {
        return Result.ok(batchService.preview(dto));
    }

    @PostMapping("/import/commit")
    public Result<BatchSubmitVO> commit(@RequestBody @Valid BatchImportCommitDTO dto) {
        return Result.ok(batchService.commit(dto));
    }

    @GetMapping(value = "/import/template", produces = "text/csv;charset=UTF-8")
    public String template(@RequestParam(defaultValue = "gen_table") String bizType) {
        return batchService.template(bizType);
    }

    @GetMapping("/progress")
    public Result<BatchProgressVO> progress(@RequestParam String batchNo) {
        return Result.ok(batchService.progress(batchNo));
    }

    @PostMapping("/items/page")
    public Result<Page<BatchItemVO>> items(@RequestBody BatchPageDTO dto) {
        return Result.ok(batchService.items(dto));
    }

    @PostMapping("/page")
    public Result<Page<BatchJobVO>> page(@RequestBody BatchPageDTO dto) {
        return Result.ok(batchService.page(dto));
    }

    @GetMapping("/overview")
    public Result<BatchOverviewVO> overview() {
        return Result.ok(batchService.overview());
    }

    @GetMapping("/detail")
    public Result<BatchJobVO> detail(@RequestParam String batchNo) {
        Page<BatchJobVO> page = batchService.page(new BatchPageDTO());
        return Result.ok(page.getRecords().stream()
                .filter(j -> batchNo.equals(j.getBatchNo())).findFirst().orElse(null));
    }

    /** 生成侧三态预览：返回 ON 时会产出的文件清单，不写盘 */
    @GetMapping("/generate/preview")
    public Result<java.util.Map<String, Object>> generatePreview() {
        java.util.Map<String, Object> data = new java.util.LinkedHashMap<>();
        data.put("mode", genBatchWriter.participatesInDefaultGeneration() ? "IN_DEFAULT_FLOW" : "INDEPENDENT");
        data.put("paths", genBatchWriter.previewPaths());
        return Result.ok(data);
    }

    /** 生成侧三态写盘：OFF/MOCK 返回空清单；ON 才真正写出 */
    @PostMapping("/generate/write")
    public Result<java.util.List<String>> generateWrite(@RequestBody java.util.Map<String, String> body) {
        String dir = body.get("targetDir");
        if (dir == null || dir.isBlank()) {
            throw new com.codegen.common.exception.BusinessException(400, "targetDir 必填");
        }
        try {
            return Result.ok(genBatchWriter.write(java.nio.file.Path.of(dir)));
        } catch (IllegalArgumentException e) {
            throw new com.codegen.common.exception.BusinessException(400, e.getMessage());
        } catch (Exception e) {
            throw new IllegalStateException("批量能力包写盘失败", e);
        }
    }
}
