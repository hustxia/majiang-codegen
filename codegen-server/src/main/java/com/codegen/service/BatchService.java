package com.codegen.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.codegen.dto.BatchCreateDTO;
import com.codegen.dto.BatchDeleteDTO;
import com.codegen.dto.BatchImportCommitDTO;
import com.codegen.dto.BatchImportPreviewDTO;
import com.codegen.dto.BatchPageDTO;
import com.codegen.vo.BatchImportPreviewVO;
import com.codegen.vo.BatchItemVO;
import com.codegen.vo.BatchJobVO;
import com.codegen.vo.BatchOverviewVO;
import com.codegen.vo.BatchProgressVO;
import com.codegen.vo.BatchSubmitVO;

/** V9.33 批量能力包服务 */
public interface BatchService {

    BatchSubmitVO create(BatchCreateDTO dto);

    BatchSubmitVO update(BatchCreateDTO dto);

    BatchSubmitVO delete(BatchDeleteDTO dto);

    BatchImportPreviewVO preview(BatchImportPreviewDTO dto);

    BatchSubmitVO commit(BatchImportCommitDTO dto);

    String template(String bizType);

    BatchProgressVO progress(String batchNo);

    Page<BatchItemVO> items(BatchPageDTO dto);

    Page<BatchJobVO> page(BatchPageDTO dto);

    BatchOverviewVO overview();
}
