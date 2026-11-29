package com.codegen.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.codegen.dto.*;
import com.codegen.vo.*;

/** 截图验收巡检服务（V4.30 M2.4 / V9.29） */
public interface InspectService {

    /** F-01 创建任务（含页面清单落库） */
    Long createTask(InspectTaskCreateDTO dto);

    /** F-05 任务分页 */
    Page<InspectTaskVO> taskPage(InspectTaskPageDTO dto);

    /** 任务详情 */
    InspectTaskVO task(Long id);

    /** F-02 触发巡检（dryRun 只返回页面清单） */
    InspectRunVO run(InspectRunDTO dto);

    /** F-05 页面结果分页 */
    Page<InspectPageVO> pagePage(InspectPagePageDTO dto);

    /** F-04 设为视觉基线 */
    Long setBaseline(InspectBaselineDTO dto);

    /** F-06 验收签名（签名后不可重跑） */
    Long sign(InspectSignatureDTO dto);

    /** F-05 看板概览（全项目聚合） */
    InspectOverviewVO overview(Long projectId);
}
