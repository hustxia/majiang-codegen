package com.codegen.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.codegen.common.exception.BusinessException;
import com.codegen.dto.ReviewFeedbackPageDTO;
import com.codegen.dto.ReviewFeedbackSubmitDTO;
import com.codegen.entity.GenQualityIssue;
import com.codegen.entity.GenQualityReport;
import com.codegen.entity.GenReviewFeedback;
import com.codegen.entity.GenReviewRuleStat;
import com.codegen.mapper.GenQualityIssueMapper;
import com.codegen.mapper.GenQualityReportMapper;
import com.codegen.mapper.GenReviewFeedbackMapper;
import com.codegen.mapper.GenReviewRuleStatMapper;
import com.codegen.quality.QualityRule;
import com.codegen.quality.QualityRuleCatalog;
import com.codegen.service.GenReviewService;
import com.codegen.vo.ReviewAnnotationVO;
import com.codegen.vo.ReviewReportVO;
import com.codegen.vo.ReviewRuleStatVO;
import com.codegen.vo.ReviewSummaryVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * V10.4 生成物审查左移实现：
 * 规则层（DET）负责文件过滤与行号定位，LLM 层专注上下文理解（沿用 M2.2）；
 * 本版补「行级审查注释报告 + 误报推翻反馈 + 置信度阈值回填闭环」。
 *
 * <p>阈值闭环（确定性）：推翻率 &lt;30% 维持 0.80；30%~50% 上调 0.90；≥50% 上调 0.95。
 * 低置信规则默认不阻断、给提示（不改 CI 门禁定义）。
 */
@Service
public class GenReviewServiceImpl implements GenReviewService {

    private static final String VERDICT_CONFIRMED = "CONFIRMED";
    private static final String VERDICT_FALSE_POSITIVE = "FALSE_POSITIVE";
    private static final BigDecimal BASE_THRESHOLD = new BigDecimal("0.80");
    private static final BigDecimal WATCH_THRESHOLD = new BigDecimal("0.90");
    private static final BigDecimal DEEP_THRESHOLD = new BigDecimal("0.95");
    private static final BigDecimal RATE_30 = new BigDecimal("0.30");
    private static final BigDecimal RATE_50 = new BigDecimal("0.50");

    @Autowired
    private GenQualityReportMapper reportMapper;

    @Autowired
    private GenQualityIssueMapper issueMapper;

    @Autowired
    private GenReviewFeedbackMapper feedbackMapper;

    @Autowired
    private GenReviewRuleStatMapper ruleStatMapper;

    @Override
    public ReviewSummaryVO summary() {
        ReviewSummaryVO vo = new ReviewSummaryVO();
        Long issueCount = issueMapper.selectCount(new LambdaQueryWrapper<>());
        vo.setIssueCount(nz(issueCount));
        vo.setReportCount(nz(reportMapper.selectCount(new LambdaQueryWrapper<>())));
        vo.setBlockerCount(nz(issueMapper.selectCount(new LambdaQueryWrapper<GenQualityIssue>()
                .eq(GenQualityIssue::getSeverity, "BLOCKER"))));
        vo.setWarnCount(nz(issueMapper.selectCount(new LambdaQueryWrapper<GenQualityIssue>()
                .eq(GenQualityIssue::getSeverity, "WARN"))));
        vo.setDetCount(nz(issueMapper.selectCount(new LambdaQueryWrapper<GenQualityIssue>()
                .eq(GenQualityIssue::getEngine, "DET"))));
        vo.setLlmCount(nz(issueMapper.selectCount(new LambdaQueryWrapper<GenQualityIssue>()
                .eq(GenQualityIssue::getEngine, "LLM"))));
        long fbTotal = nz(feedbackMapper.selectCount(new LambdaQueryWrapper<>()));
        long dismiss = nz(feedbackMapper.selectCount(new LambdaQueryWrapper<GenReviewFeedback>()
                .eq(GenReviewFeedback::getVerdict, VERDICT_FALSE_POSITIVE)));
        vo.setFeedbackTotal(fbTotal);
        vo.setDismissCount(dismiss);
        vo.setDismissRate(fbTotal == 0 ? BigDecimal.ZERO
                : BigDecimal.valueOf(dismiss).divide(BigDecimal.valueOf(fbTotal), 4, RoundingMode.HALF_UP));
        vo.setAdjustedRuleCount(nz(ruleStatMapper.selectCount(new LambdaQueryWrapper<GenReviewRuleStat>()
                .eq(GenReviewRuleStat::getAdjusted, 1))));
        vo.setRuleCount(QualityRuleCatalog.all().size());
        return vo;
    }

    @Override
    public List<ReviewRuleStatVO> ruleStats() {
        Map<String, GenReviewRuleStat> statMap = new HashMap<>();
        for (GenReviewRuleStat s : ruleStatMapper.selectList(new LambdaQueryWrapper<>())) {
            statMap.put(s.getRuleId(), s);
        }
        List<ReviewRuleStatVO> list = new ArrayList<>();
        for (QualityRule rule : QualityRuleCatalog.all()) {
            ReviewRuleStatVO vo = new ReviewRuleStatVO();
            vo.setRuleId(rule.id());
            vo.setTitle(rule.title());
            vo.setEngine(rule.engine().name());
            vo.setSeverity(rule.severity().name());
            GenReviewRuleStat s = statMap.get(rule.id());
            if (s != null) {
                vo.setTotalFeedback(nzInt(s.getTotalFeedback()));
                vo.setDismissCount(nzInt(s.getDismissCount()));
                vo.setDismissRate(s.getDismissRate() == null ? BigDecimal.ZERO : s.getDismissRate());
                vo.setConfidenceThreshold(s.getConfidenceThreshold() == null ? BASE_THRESHOLD : s.getConfidenceThreshold());
                vo.setAdjusted(s.getAdjusted() == null ? 0 : s.getAdjusted());
                vo.setAdjustReason(s.getAdjustReason() == null ? "" : s.getAdjustReason());
            }
            list.add(vo);
        }
        list.sort(Comparator
                .comparing((ReviewRuleStatVO v) -> v.getTotalFeedback() == null ? 0 : v.getTotalFeedback(),
                        Comparator.reverseOrder())
                .thenComparing(ReviewRuleStatVO::getRuleId));
        return list;
    }

    @Override
    public ReviewRuleStatVO submitFeedback(ReviewFeedbackSubmitDTO dto) {
        if (dto == null || dto.getIssueId() == null) {
            throw new BusinessException(400, "issueId 不能为空");
        }
        String verdict = dto.getVerdict() == null ? "" : dto.getVerdict().trim().toUpperCase();
        if (!VERDICT_CONFIRMED.equals(verdict) && !VERDICT_FALSE_POSITIVE.equals(verdict)) {
            throw new BusinessException(400, "verdict 只能是 CONFIRMED 或 FALSE_POSITIVE");
        }
        GenQualityIssue issue = issueMapper.selectById(dto.getIssueId());
        if (issue == null) {
            throw new BusinessException(400, "问题不存在: " + dto.getIssueId());
        }
        String reviewer = StringUtils.hasText(dto.getReviewer()) ? dto.getReviewer().trim() : "admin";
        String reason = dto.getReason() == null ? "" : dto.getReason().trim();

        GenReviewFeedback exist = feedbackMapper.selectOne(new LambdaQueryWrapper<GenReviewFeedback>()
                .eq(GenReviewFeedback::getIssueId, issue.getId())
                .last("limit 1"));
        if (exist == null) {
            GenReviewFeedback fb = new GenReviewFeedback();
            fb.setIssueId(issue.getId());
            fb.setReportId(issue.getReportId());
            fb.setRuleId(issue.getRuleId());
            fb.setEngine(issue.getEngine());
            fb.setVerdict(verdict);
            fb.setReason(reason);
            fb.setReviewer(reviewer);
            feedbackMapper.insert(fb);
        } else {
            exist.setVerdict(verdict);
            exist.setReason(reason);
            exist.setReviewer(reviewer);
            feedbackMapper.updateById(exist);
        }
        return recomputeRuleStat(issue.getRuleId());
    }

    /**
     * 推翻率回填：按规则重算反馈 -> 推翻率 -> 置信度阈值（闭环）。
     */
    private ReviewRuleStatVO recomputeRuleStat(String ruleId) {
        List<GenReviewFeedback> fbs = feedbackMapper.selectList(new LambdaQueryWrapper<GenReviewFeedback>()
                .eq(GenReviewFeedback::getRuleId, ruleId));
        int total = fbs.size();
        int dismiss = (int) fbs.stream().filter(f -> VERDICT_FALSE_POSITIVE.equals(f.getVerdict())).count();
        BigDecimal rate = total == 0 ? BigDecimal.ZERO
                : BigDecimal.valueOf(dismiss).divide(BigDecimal.valueOf(total), 4, RoundingMode.HALF_UP);

        BigDecimal threshold;
        int adjusted;
        String reason;
        if (total == 0) {
            threshold = BASE_THRESHOLD;
            adjusted = 0;
            reason = "暂无反馈，维持基线 0.80";
        } else if (rate.compareTo(RATE_50) >= 0) {
            threshold = DEEP_THRESHOLD;
            adjusted = 1;
            reason = "推翻率 " + pct(rate) + " ≥ 50% → 阈值 0.80→0.95，该规则命中转入观察（低置信只提示）";
        } else if (rate.compareTo(RATE_30) >= 0) {
            threshold = WATCH_THRESHOLD;
            adjusted = 1;
            reason = "推翻率 " + pct(rate) + " ≥ 30% → 阈值 0.80→0.90，低置信命中默认不阻断只提示";
        } else {
            threshold = BASE_THRESHOLD;
            adjusted = 0;
            reason = "推翻率 " + pct(rate) + " < 30%，维持基线 0.80";
        }

        QualityRule rule = QualityRuleCatalog.byId(ruleId);
        GenReviewRuleStat stat = ruleStatMapper.selectOne(new LambdaQueryWrapper<GenReviewRuleStat>()
                .eq(GenReviewRuleStat::getRuleId, ruleId)
                .last("limit 1"));
        if (stat == null) {
            stat = new GenReviewRuleStat();
            stat.setRuleId(ruleId);
        }
        stat.setRuleTitle(rule != null ? rule.title() : ruleId);
        stat.setEngine(rule != null ? rule.engine().name()
                : (fbs.isEmpty() ? "DET" : fbs.get(0).getEngine()));
        stat.setSeverity(rule != null ? rule.severity().name() : "WARN");
        stat.setTotalFeedback(total);
        stat.setDismissCount(dismiss);
        stat.setDismissRate(rate);
        stat.setConfidenceThreshold(threshold);
        stat.setAdjusted(adjusted);
        stat.setAdjustReason(reason);
        if (stat.getId() == null) {
            ruleStatMapper.insert(stat);
        } else {
            ruleStatMapper.updateById(stat);
        }

        ReviewRuleStatVO vo = new ReviewRuleStatVO();
        vo.setRuleId(ruleId);
        vo.setTitle(stat.getRuleTitle());
        vo.setEngine(stat.getEngine());
        vo.setSeverity(stat.getSeverity());
        vo.setTotalFeedback(total);
        vo.setDismissCount(dismiss);
        vo.setDismissRate(rate);
        vo.setConfidenceThreshold(threshold);
        vo.setAdjusted(adjusted);
        vo.setAdjustReason(reason);
        return vo;
    }

    @Override
    public Page<GenReviewFeedback> feedbackPage(ReviewFeedbackPageDTO dto) {
        LambdaQueryWrapper<GenReviewFeedback> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(StringUtils.hasText(dto.getRuleId()), GenReviewFeedback::getRuleId, dto.getRuleId());
        wrapper.eq(StringUtils.hasText(dto.getVerdict()), GenReviewFeedback::getVerdict, dto.getVerdict());
        wrapper.orderByDesc(GenReviewFeedback::getId);
        int pageNum = dto.getPageNum() == null || dto.getPageNum() < 1 ? 1 : dto.getPageNum();
        int pageSize = dto.getPageSize() == null || dto.getPageSize() < 1 ? 10 : dto.getPageSize();
        return feedbackMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
    }

    @Override
    public ReviewAnnotationVO annotation(Long reportId) {
        GenQualityReport report = reportId == null ? null : reportMapper.selectById(reportId);
        if (report == null) {
            throw new BusinessException(400, "报告不存在: " + reportId);
        }
        List<GenQualityIssue> issues = issueMapper.selectList(new LambdaQueryWrapper<GenQualityIssue>()
                .eq(GenQualityIssue::getReportId, reportId)
                .orderByAsc(GenQualityIssue::getFilePath)
                .orderByAsc(GenQualityIssue::getLineNo)
                .orderByAsc(GenQualityIssue::getId));

        Map<Long, GenReviewFeedback> fbMap = new HashMap<>();
        if (!issues.isEmpty()) {
            List<Long> issueIds = new ArrayList<>();
            for (GenQualityIssue i : issues) {
                issueIds.add(i.getId());
            }
            List<GenReviewFeedback> fbs = feedbackMapper.selectList(new LambdaQueryWrapper<GenReviewFeedback>()
                    .in(GenReviewFeedback::getIssueId, issueIds));
            for (GenReviewFeedback fb : fbs) {
                fbMap.put(fb.getIssueId(), fb);
            }
        }

        Map<String, ReviewAnnotationVO.FileGroup> groups = new LinkedHashMap<>();
        for (GenQualityIssue issue : issues) {
            String filePath = issue.getFilePath() == null ? "" : issue.getFilePath();
            ReviewAnnotationVO.FileGroup group = groups.computeIfAbsent(filePath, k -> {
                ReviewAnnotationVO.FileGroup g = new ReviewAnnotationVO.FileGroup();
                g.setFilePath(k);
                return g;
            });
            ReviewAnnotationVO.LineAnnotation line = new ReviewAnnotationVO.LineAnnotation();
            line.setIssueId(issue.getId());
            line.setLineNo(issue.getLineNo() == null ? 0L : issue.getLineNo());
            line.setRuleId(issue.getRuleId());
            QualityRule rule = QualityRuleCatalog.byId(issue.getRuleId());
            line.setRuleTitle(rule != null ? rule.title() : "");
            line.setEngine(issue.getEngine());
            line.setSeverity(issue.getSeverity());
            line.setMessage(issue.getMessage());
            line.setBadSnippet(issue.getBadSnippet());
            line.setFixSnippet(issue.getFixSnippet());
            GenReviewFeedback fb = fbMap.get(issue.getId());
            if (fb != null) {
                line.setFeedbackVerdict(fb.getVerdict());
                line.setFeedbackReason(fb.getReason());
            }
            group.getLines().add(line);
            group.setIssueCount(group.getIssueCount() + 1);
            if ("LLM".equals(issue.getEngine())) {
                group.setLlmCount(group.getLlmCount() + 1);
            } else {
                group.setDetCount(group.getDetCount() + 1);
            }
        }

        ReviewAnnotationVO vo = new ReviewAnnotationVO();
        vo.setReportId(report.getId());
        vo.setProjectId(report.getProjectId());
        vo.setStatus(report.getStatus());
        vo.setIssueCount(issues.size());
        vo.setFileCount(groups.size());
        vo.setFiles(new ArrayList<>(groups.values()));
        return vo;
    }

    @Override
    public List<ReviewReportVO> reports(int limit) {
        int lim = Math.max(1, Math.min(limit, 100));
        List<GenQualityReport> rows = reportMapper.selectList(new LambdaQueryWrapper<GenQualityReport>()
                .orderByDesc(GenQualityReport::getId)
                .last("limit " + lim));
        List<ReviewReportVO> list = new ArrayList<>();
        for (GenQualityReport r : rows) {
            ReviewReportVO vo = new ReviewReportVO();
            vo.setId(r.getId());
            vo.setProjectId(r.getProjectId());
            vo.setStatus(r.getStatus());
            vo.setBlockerCount(nzInt(r.getBlockerCount()));
            vo.setWarnCount(nzInt(r.getWarnCount()));
            vo.setIssueCount(nzInt(r.getIssueCount()));
            vo.setFileCount(nzInt(r.getFileCount()));
            vo.setCreateTime(r.getCreateTime());
            list.add(vo);
        }
        return list;
    }

    private static long nz(Long v) {
        return v == null ? 0L : v;
    }

    private static int nzInt(Integer v) {
        return v == null ? 0 : v;
    }

    private static String pct(BigDecimal rate) {
        return rate.multiply(BigDecimal.valueOf(100)).setScale(1, RoundingMode.HALF_UP) + "%";
    }
}
