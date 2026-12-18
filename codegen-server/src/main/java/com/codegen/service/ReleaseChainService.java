package com.codegen.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.codegen.dto.ReleaseChainCreateDTO;
import com.codegen.dto.ReleaseInspectDTO;
import com.codegen.dto.ReleasePageDTO;
import com.codegen.dto.ReleaseSignDTO;
import com.codegen.vo.ReleaseChainVO;
import com.codegen.vo.ReleaseOverviewVO;
import com.codegen.vo.GenQualityGateVO;

import java.util.List;

/**
 * 集成发布交付链服务（V4.30 W13 / V9.30）。
 *
 * <p>一条链 = 一次「门禁→巡检→签名」出厂联调。编排只做状态机与转发：
 * 门禁调 {@link QualityGateService}，巡检/签名复用 {@link InspectService}，不重写业务。
 */
public interface ReleaseChainService {

    /** F-02 创建链（同项目未完结链互斥） */
    Long create(ReleaseChainCreateDTO dto);

    /** F-06 链分页 */
    Page<ReleaseChainVO> page(ReleasePageDTO dto);

    /** F-06 链详情（含三卡点摘要） */
    ReleaseChainVO detail(Long id);

    /** F-03 门禁卡点：INIT/GATE_FAIL 可跑，blocked → GATE_FAIL */
    GenQualityGateVO runGate(Long id, List<Long> tableIds);

    /** F-04 巡检卡点：GATE_PASS 可跑，绑定既有任务或新建后触发 run */
    ReleaseChainVO.InspectSummary runInspect(Long id, ReleaseInspectDTO dto);

    /** F-05 签名卡点：PASS 需 INSPECT_PASS；REJECT 任意未签名态允许 */
    Long sign(Long id, ReleaseSignDTO dto);

    /** F-06 汇总 */
    ReleaseOverviewVO overview(Long projectId);
}
