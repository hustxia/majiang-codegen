package com.codegen.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.codegen.dto.ContextCompactDTO;
import com.codegen.dto.ContextInjectDTO;
import com.codegen.dto.ContextLogPageDTO;
import com.codegen.dto.SpecSnippetSaveDTO;
import com.codegen.entity.GenContextCompressLog;
import com.codegen.entity.GenSpecSnippet;
import com.codegen.vo.ContextCompactVO;
import com.codegen.vo.ContextInjectVO;
import com.codegen.vo.ContextSummaryVO;

import java.util.List;

/** V10.7 上下文工程服务 */
public interface ContextEngineeringService {

    List<GenSpecSnippet> snippets(String scene);

    GenSpecSnippet saveSnippet(SpecSnippetSaveDTO dto);

    ContextCompactVO compact(ContextCompactDTO dto);

    ContextInjectVO inject(ContextInjectDTO dto);

    Page<GenContextCompressLog> logsPage(ContextLogPageDTO dto);

    ContextSummaryVO summary();
}
