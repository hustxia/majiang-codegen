package com.codegen.service;

import com.codegen.dto.PolishApplyDTO;
import com.codegen.dto.PolishCorrectDTO;
import com.codegen.dto.PolishPageDTO;
import com.codegen.vo.PolishApplyVO;
import com.codegen.vo.PolishCandidateVO;
import com.codegen.vo.PolishDashboardVO;
import com.codegen.vo.PolishMetricVO;
import com.codegen.vo.PolishScanVO;
import com.codegen.vo.PolishSyncLogVO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import java.util.List;

/**
 * 枚举与关联后处理引擎（V4.30 M2.3）。
 *
 * <p>枚举识别复用 {@link DictDetectService}（单一实现原则），本服务只负责：
 * 候选汇总、关联识别、三处同步、命中度统计。
 */
public interface PolishService {

    /** 扫描项目下所有表，生成 ENUM + REF 候选（幂等：已存在跳过） */
    PolishScanVO scan(Long projectId);

    /** 候选分页 */
    Page<PolishCandidateVO> candidatePage(PolishPageDTO dto);

    /** 应用同步（dryRun 默认 true，不写盘） */
    PolishApplyVO apply(PolishApplyDTO dto);

    /** 手动纠正候选目标（source=MANUAL，置信度置 1） */
    void correct(PolishCorrectDTO dto);

    /** 命中度：按项目最新快照，分母 0 时 rate=null */
    PolishMetricVO metric(Long projectId);

    /** 同步留痕分页 */
    Page<PolishSyncLogVO> syncLogPage(PolishPageDTO dto);

    /** 质量看板：按类型与状态聚合，指标全部由后端计算 */
    PolishDashboardVO dashboard(Long projectId);

    /** 转人工：只改 source=MANUAL，保持 PENDING，不写字段元数据 */
    void markManual(Long id);

    /** 标记误判：仅未应用项可标记，置 REJECTED；已应用项拒绝 */
    void markFalsePositive(Long id);
}
