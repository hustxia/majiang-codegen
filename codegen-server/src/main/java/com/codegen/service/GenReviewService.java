package com.codegen.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.codegen.dto.ReviewFeedbackPageDTO;
import com.codegen.dto.ReviewFeedbackSubmitDTO;
import com.codegen.entity.GenReviewFeedback;
import com.codegen.vo.ReviewAnnotationVO;
import com.codegen.vo.ReviewReportVO;
import com.codegen.vo.ReviewRuleStatVO;
import com.codegen.vo.ReviewSummaryVO;

import java.util.List;

/**
 * V10.4 生成物审查左移服务：行级审查注释 + 误报推翻反馈 + 规则置信度阈值回填闭环。
 */
public interface GenReviewService {

    /** 审查总览（报告/问题/引擎分布/反馈与推翻率/阈值调整） */
    ReviewSummaryVO summary();

    /** 52 条规则的置信度阈值与反馈统计（未反馈规则按基线 0.80） */
    List<ReviewRuleStatVO> ruleStats();

    /** 提交人工反馈（CONFIRMED / FALSE_POSITIVE），同 issue 幂等覆盖，随后重算规则阈值 */
    ReviewRuleStatVO submitFeedback(ReviewFeedbackSubmitDTO dto);

    /** 反馈台账分页 */
    Page<GenReviewFeedback> feedbackPage(ReviewFeedbackPageDTO dto);

    /** 行级审查注释报告（按文件分组、行号升序） */
    ReviewAnnotationVO annotation(Long reportId);

    /** 近期质量报告列表（供前端选择查看注释） */
    List<ReviewReportVO> reports(int limit);
}
