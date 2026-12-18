package com.codegen.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.codegen.common.result.Result;
import com.codegen.dto.VisualDeliveryPageDTO;
import com.codegen.dto.VisualRenderDTO;
import com.codegen.dto.VisualVerifyDTO;
import com.codegen.entity.GenVisualDelivery;
import com.codegen.entity.GenVisualFrame;
import com.codegen.service.VisualDeliveryService;
import com.codegen.vo.VisualRenderVO;
import com.codegen.vo.VisualSummaryVO;
import com.codegen.vo.VisualVerifyVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** V10.9 视觉交付流水线接口 */
@Tag(name = "视觉交付", description = "V10.9：关键帧 + 回归签名 + 可复现")
@RestController
@RequestMapping("/gen/visual")
public class VisualDeliveryController {

    @Autowired
    private VisualDeliveryService service;

    @Operation(summary = "渲染交付（步骤 → 关键帧 → 签名 → 比对）")
    @PostMapping("/render")
    public Result<VisualRenderVO> render(@RequestBody @Valid VisualRenderDTO dto) {
        return Result.ok(service.render(dto));
    }

    @Operation(summary = "验签（重算清单摘要 vs 存储签名）")
    @PostMapping("/verify")
    public Result<VisualVerifyVO> verify(@RequestBody @Valid VisualVerifyDTO dto) {
        return Result.ok(service.verify(dto));
    }

    @Operation(summary = "交付详情")
    @GetMapping("/delivery/{id}")
    public Result<GenVisualDelivery> detail(@PathVariable("id") Long id) {
        return Result.ok(service.detail(id));
    }

    @Operation(summary = "关键帧列表")
    @GetMapping("/delivery/{id}/frames")
    public Result<List<GenVisualFrame>> frames(@PathVariable("id") Long id) {
        return Result.ok(service.frames(id));
    }

    @Operation(summary = "交付记录分页")
    @PostMapping("/deliveries/page")
    public Result<Page<GenVisualDelivery>> deliveriesPage(@RequestBody VisualDeliveryPageDTO dto) {
        return Result.ok(service.deliveriesPage(dto));
    }

    @Operation(summary = "视觉交付总览")
    @GetMapping("/summary")
    public Result<VisualSummaryVO> summary() {
        return Result.ok(service.summary());
    }
}
