package com.codegen.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.codegen.common.exception.BusinessException;
import com.codegen.dto.ContextCompactDTO;
import com.codegen.dto.ContextInjectDTO;
import com.codegen.dto.ContextLogPageDTO;
import com.codegen.dto.SpecSnippetSaveDTO;
import com.codegen.entity.GenContextCompressLog;
import com.codegen.entity.GenSpecSnippet;
import com.codegen.mapper.GenContextCompressLogMapper;
import com.codegen.mapper.GenSpecSnippetMapper;
import com.codegen.service.ContextEngineeringService;
import com.codegen.vo.ContextCompactVO;
import com.codegen.vo.ContextInjectVO;
import com.codegen.vo.ContextSummaryVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/** V10.7 上下文工程服务实现：压缩评测 + 规范热注入 + 台账/总览 */
@Service
public class ContextEngineeringServiceImpl implements ContextEngineeringService {

    @Autowired private GenContextCompressLogMapper logMapper;
    @Autowired private GenSpecSnippetMapper snippetMapper;

    @Override
    public List<GenSpecSnippet> snippets(String scene) {
        LambdaQueryWrapper<GenSpecSnippet> q = new LambdaQueryWrapper<>();
        if (scene != null && !scene.isBlank()) {
            q.and(w -> w.eq(GenSpecSnippet::getScene, scene).or().eq(GenSpecSnippet::getScene, "GENERAL"));
        }
        q.eq(GenSpecSnippet::getEnabled, 1)
         .orderByAsc(GenSpecSnippet::getPriority)
         .orderByAsc(GenSpecSnippet::getSnippetKey);
        return snippetMapper.selectList(q);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public GenSpecSnippet saveSnippet(SpecSnippetSaveDTO dto) {
        String key = dto.getSnippetKey() == null ? "" : dto.getSnippetKey().trim();
        if (key.isEmpty()) {
            throw new BusinessException(400, "snippetKey 不能为空");
        }
        GenSpecSnippet item;
        if (dto.getId() != null) {
            item = snippetMapper.selectById(dto.getId());
            if (item == null) {
                throw new BusinessException(404, "规范片段不存在");
            }
        } else {
            Long exists = snippetMapper.selectCount(new LambdaQueryWrapper<GenSpecSnippet>()
                    .eq(GenSpecSnippet::getSnippetKey, key));
            if (exists != null && exists > 0) {
                throw new BusinessException(400, "snippetKey 已存在：" + key);
            }
            item = new GenSpecSnippet();
            item.setSnippetKey(key);
            item.setHitCount(0);
        }
        if (dto.getTitle() != null) item.setTitle(dto.getTitle());
        if (dto.getScene() != null) item.setScene(dto.getScene());
        if (dto.getContent() != null) item.setContent(dto.getContent());
        if (dto.getTokenCost() != null) item.setTokenCost(dto.getTokenCost());
        if (dto.getPriority() != null) item.setPriority(dto.getPriority());
        if (dto.getEnabled() != null) item.setEnabled(dto.getEnabled());
        if (item.getEnabled() == null) item.setEnabled(1);
        if (item.getScene() == null) item.setScene("FRONTEND");
        if (item.getTokenCost() == null) item.setTokenCost(0);
        if (item.getPriority() == null) item.setPriority(100);
        if (dto.getId() != null) {
            snippetMapper.updateById(item);
        } else {
            snippetMapper.insert(item);
        }
        return item;
    }

    @Override
    public ContextCompactVO compact(ContextCompactDTO dto) {
        long t0 = System.nanoTime();
        boolean keepVar = dto.getKeepVarComment() == null || dto.getKeepVarComment();
        ContextCompressor.Result r;
        try {
            r = ContextCompressor.compress(dto.getRaw(), keepVar);
        } catch (IllegalArgumentException e) {
            throw new BusinessException(400, e.getMessage());
        }
        ContextCompactVO vo = new ContextCompactVO();
        vo.setCompressed(r.compressed());
        vo.setRawChars(dto.getRaw() == null ? 0 : dto.getRaw().length());
        vo.setCompressedChars(r.compressed().length());
        vo.setRawTokens(r.rawTokens());
        vo.setCompressedTokens(r.compressedTokens());
        vo.setReductionPct(r.reductionPct());
        vo.setVariables(r.variables());
        vo.setContractOk(r.contractOk());
        vo.setSteps(r.steps());

        if (Boolean.TRUE.equals(dto.getSave())) {
            GenContextCompressLog log = new GenContextCompressLog();
            log.setScene(normalizeScene(dto.getScene()));
            log.setRawChars(vo.getRawChars());
            log.setCompressedChars(vo.getCompressedChars());
            log.setRawTokens(vo.getRawTokens());
            log.setCompressedTokens(vo.getCompressedTokens());
            log.setReductionPct(BigDecimal.valueOf(r.reductionPct()).setScale(2, RoundingMode.HALF_UP));
            log.setVariableCount(r.variables().size());
            log.setContractOk(r.contractOk() ? 1 : 0);
            log.setCostMs((int) ((System.nanoTime() - t0) / 1_000_000));
            log.setSteps(String.join(",", r.steps()));
            logMapper.insert(log);
            vo.setLogId(log.getId());
        }
        return vo;
    }

    @Override
    public ContextInjectVO inject(ContextInjectDTO dto) {
        List<GenSpecSnippet> pool = snippets(dto.getScene());
        int budget = dto.getBudget() == null ? 0 : Math.max(0, dto.getBudget());
        SpecInjector.Result r = SpecInjector.inject(dto.getScene(), dto.getFiles(), pool, budget);
        ContextInjectVO vo = new ContextInjectVO();
        List<ContextInjectVO.SpecHitVO> hits = new ArrayList<>();
        for (SpecInjector.Hit h : r.hits()) {
            ContextInjectVO.SpecHitVO hv = new ContextInjectVO.SpecHitVO();
            hv.setSnippetKey(h.snippetKey());
            hv.setTitle(h.title());
            hv.setTokenCost(h.tokenCost());
            hits.add(hv);
        }
        vo.setHits(hits);
        vo.setInjected(r.injected());
        vo.setInjectedTokens(r.injectedTokens());
        vo.setSkippedTokens(r.skippedTokens());
        vo.setReasons(r.reasons());
        return vo;
    }

    @Override
    public Page<GenContextCompressLog> logsPage(ContextLogPageDTO dto) {
        int pageNum = dto.getPageNum() == null || dto.getPageNum() < 1 ? 1 : dto.getPageNum();
        int pageSize = dto.getPageSize() == null || dto.getPageSize() < 1 ? 10 : Math.min(dto.getPageSize(), 200);
        LambdaQueryWrapper<GenContextCompressLog> q = new LambdaQueryWrapper<>();
        if (dto.getScene() != null && !dto.getScene().isBlank()) {
            q.eq(GenContextCompressLog::getScene, dto.getScene());
        }
        q.orderByDesc(GenContextCompressLog::getCreateTime);
        return logMapper.selectPage(new Page<>(pageNum, pageSize), q);
    }

    @Override
    public ContextSummaryVO summary() {
        ContextSummaryVO vo = new ContextSummaryVO();
        List<GenContextCompressLog> logs = logMapper.selectList(null);
        vo.setEvalCount((long) logs.size());
        long ok = 0, fail = 0, sumRed = 0, sumInj = 0;
        for (GenContextCompressLog l : logs) {
            if (l.getContractOk() != null && l.getContractOk() == 1) ok++; else fail++;
            if (l.getReductionPct() != null) sumRed += l.getReductionPct().longValue();
            if (l.getInjectedTokens() != null) sumInj += l.getInjectedTokens();
        }
        vo.setContractOkCount(ok);
        vo.setContractFailCount(fail);
        if (!logs.isEmpty()) {
            vo.setAvgReductionPct(BigDecimal.valueOf(sumRed).divide(BigDecimal.valueOf(logs.size()), 2, RoundingMode.HALF_UP).doubleValue());
            vo.setAvgInjectedTokens(BigDecimal.valueOf(sumInj).divide(BigDecimal.valueOf(logs.size()), 2, RoundingMode.HALF_UP).doubleValue());
        }
        Long snips = snippetMapper.selectCount(new LambdaQueryWrapper<GenSpecSnippet>().eq(GenSpecSnippet::getEnabled, 1));
        vo.setSnippetTotal(snips == null ? 0L : snips);
        long hits = 0;
        for (GenSpecSnippet s : snippetMapper.selectList(null)) {
            if (s.getHitCount() != null) hits += s.getHitCount();
        }
        vo.setSpecHitTotal(hits);
        return vo;
    }

    private static String normalizeScene(String scene) {
        if (scene == null || scene.isBlank()) return "GENERAL";
        String s = scene.trim().toUpperCase();
        return switch (s) {
            case "FRONTEND", "BACKEND", "GENERAL" -> s;
            default -> "GENERAL";
        };
    }
}
