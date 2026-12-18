package com.codegen.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.codegen.dto.VisualDeliveryPageDTO;
import com.codegen.dto.VisualRenderDTO;
import com.codegen.dto.VisualVerifyDTO;
import com.codegen.entity.GenVisualDelivery;
import com.codegen.vo.VisualRenderVO;
import com.codegen.vo.VisualSummaryVO;
import com.codegen.vo.VisualVerifyVO;

import java.util.List;

/** V10.9 视觉交付流水线服务 */
public interface VisualDeliveryService {

    VisualRenderVO render(VisualRenderDTO dto);

    VisualVerifyVO verify(VisualVerifyDTO dto);

    GenVisualDelivery detail(Long id);

    List<com.codegen.entity.GenVisualFrame> frames(Long deliveryId);

    Page<GenVisualDelivery> deliveriesPage(VisualDeliveryPageDTO dto);

    VisualSummaryVO summary();
}
