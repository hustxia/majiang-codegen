package com.codegen.service;

import com.codegen.dto.SpecGateSaveDTO;
import com.codegen.entity.GenSpecGate;
import com.codegen.vo.SpecGateStatusVO;

import java.util.List;

/** V10.3 Spec-First 工件卡点服务。 */
public interface SpecGateService {

    /** 放行状态看板（含每类工件状态与 blocking）。 */
    SpecGateStatusVO status(Long projectId);

    /** 流水线 model 步骤前的 check 判定（与 status 同源）。 */
    SpecGateStatusVO check(Long projectId);

    /** 保存/覆盖项目卡点配置（幂等）。 */
    GenSpecGate saveConfig(SpecGateSaveDTO dto);

    /** 取项目卡点配置，无则返回默认（五类全必需、启用）。 */
    GenSpecGate config(Long projectId);

    /** 五类工件默认集。 */
    List<String> defaultTypes();
}
