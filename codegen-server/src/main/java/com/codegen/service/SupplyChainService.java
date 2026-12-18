package com.codegen.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.codegen.dto.SupplyScanDTO;
import com.codegen.dto.SupplyScanPageDTO;
import com.codegen.dto.SupplyWaiveDTO;
import com.codegen.entity.GenSupplyGate;
import com.codegen.vo.SupplyScanVO;
import com.codegen.vo.SupplySbomVO;
import com.codegen.vo.SupplySummaryVO;
import com.codegen.vo.SupplyWaiveVO;

/** V10.10 供应链安全服务 */
public interface SupplyChainService {

    SupplyScanVO scan(SupplyScanDTO dto);

    SupplyWaiveVO waive(SupplyWaiveDTO dto);

    SupplySbomVO sbom(Long sbomId);

    Page<GenSupplyGate> scansPage(SupplyScanPageDTO dto);

    SupplySummaryVO summary();
}
