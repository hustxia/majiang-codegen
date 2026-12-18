package com.codegen.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.codegen.dto.InferLogPageDTO;
import com.codegen.dto.InferPolicySaveDTO;
import com.codegen.dto.InferRouteDTO;
import com.codegen.entity.GenInferRouteLog;
import com.codegen.entity.GenInferRoutePolicy;
import com.codegen.vo.InferRouteVO;
import com.codegen.vo.InferSummaryVO;

import java.util.List;

/** V10.8 云边推理路由服务 */
public interface InferRouteService {

    List<GenInferRoutePolicy> policies();

    GenInferRoutePolicy savePolicy(InferPolicySaveDTO dto);

    InferRouteVO route(InferRouteDTO dto);

    Page<GenInferRouteLog> logsPage(InferLogPageDTO dto);

    InferSummaryVO summary();
}
