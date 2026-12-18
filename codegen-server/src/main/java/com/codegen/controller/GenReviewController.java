package com.codegen.controller;

import com.codegen.common.result.Result;
import com.codegen.dto.ReviewFeedbackPageDTO;
import com.codegen.dto.ReviewFeedbackSubmitDTO;
import com.codegen.service.GenReviewService;
import com.codegen.vo.ReviewAnnotationVO;
import com.codegen.vo.ReviewReportVO;
import com.codegen.vo.ReviewRuleStatVO;
import com.codegen.vo.ReviewSummaryVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * V10.4 生成物审查左移接口：行级审查注释 / 误报推翻反馈 / 置信度阈值回填闭环。
 */
@Tag(name = "生成物审查", description = "V10.4：AI Code Review 左移——行级注释、误报推翻、阈值回填")
@RestController
@RequestMapping("/gen/review")
public class GenReviewController {

    @Autowired
    private GenReviewService reviewService;

    @Operation(summary = "审查总览（问题/引擎分布/反馈/推翻率/阈值调整）")
    @GetMapping("/summary")
    public Result<ReviewSummaryVO> summary() {
        return Result.ok(reviewService.summary());
    }

    @Operation(summary = "规则置信度阈值列表（52 条规则 + 回填统计）")
    @GetMapping("/rule-stats")
    public Result<List<ReviewRuleStatVO>> ruleStats() {
        return Result.ok(reviewService.ruleStats());
    }

    @Operation(summary = "提交误报推翻/确认反馈，返回重算后的规则阈值")
    @PostMapping("/feedback")
    public Result<ReviewRuleStatVO> feedback(@RequestBody ReviewFeedbackSubmitDTO dto) {
        return Result.ok(reviewService.submitFeedback(dto));
    }

    @Operation(summary = "反馈台账分页")
    @PostMapping("/feedback/page")
    public Result<?> feedbackPage(@RequestBody ReviewFeedbackPageDTO dto) {
        return Result.ok(reviewService.feedbackPage(dto));
    }

    @Operation(summary = "行级审查注释报告（按文件分组、行号升序）")
    @GetMapping("/annotation/{reportId}")
    public Result<ReviewAnnotationVO> annotation(@PathVariable("reportId") Long reportId) {
        return Result.ok(reviewService.annotation(reportId));
    }

    @Operation(summary = "近期质量报告列表（供选择查看注释）")
    @GetMapping("/reports")
    public Result<List<ReviewReportVO>> reports(@RequestParam(value = "limit", defaultValue = "20") int limit) {
        return Result.ok(reviewService.reports(limit));
    }
}
