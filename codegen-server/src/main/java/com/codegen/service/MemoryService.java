package com.codegen.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.codegen.dto.*;
import com.codegen.vo.*;

/**
 * 跨会话生成记忆服务（V7.30 M3.1 / V9.32）。
 */
public interface MemoryService {

    Page<MemoryItemVO> page(MemoryPageDTO dto);

    MemoryOverviewVO overview(Long projectId);

    MemoryItemVO detail(Long id);

    Long create(MemoryItemDTO dto);

    Long update(Long id, MemoryItemDTO dto);

    Long toggle(Long id, MemoryToggleDTO dto);

    boolean delete(Long id);

    /** 从 CONSTITUTION / 门禁 / 巡检签名 / 发布链增量捕获记忆 */
    MemoryCaptureVO capture(MemoryCaptureDTO dto);

    /** 本地向量召回 + 注入文本 + 日志落库 */
    MemoryRecallVO recall(MemoryRecallDTO dto);

    Page<MemoryRecallLogVO> recallLogPage(MemoryRecallLogPageDTO dto);
}
