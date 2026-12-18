package com.codegen.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.codegen.common.exception.BusinessException;
import com.codegen.dto.VisualDeliveryPageDTO;
import com.codegen.dto.VisualRenderDTO;
import com.codegen.dto.VisualVerifyDTO;
import com.codegen.entity.GenVisualDelivery;
import com.codegen.entity.GenVisualFrame;
import com.codegen.mapper.GenVisualDeliveryMapper;
import com.codegen.mapper.GenVisualFrameMapper;
import com.codegen.service.VisualDeliveryService;
import com.codegen.vo.VisualRenderVO;
import com.codegen.vo.VisualSummaryVO;
import com.codegen.vo.VisualVerifyVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/** V10.9 视觉交付服务实现 */
@Service
public class VisualDeliveryServiceImpl implements VisualDeliveryService {

    @Autowired private GenVisualDeliveryMapper deliveryMapper;
    @Autowired private GenVisualFrameMapper frameMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public VisualRenderVO render(VisualRenderDTO dto) {
        long t0 = System.nanoTime();
        List<FrameSequencer.Step> steps = new ArrayList<>();
        for (VisualRenderDTO.StepDTO s : dto.getSteps()) {
            steps.add(new FrameSequencer.Step(s.getPage(), s.getDescription()));
        }
        String seed = dto.getSeed() == null || dto.getSeed().isBlank() ? "v10.9-baseline" : dto.getSeed();

        // 基线帧（0 表示不比对）
        List<FrameSequencer.Frame> baseline = null;
        long baselineId = dto.getBaselineId() == null ? 0L : dto.getBaselineId();
        if (baselineId > 0) {
            GenVisualDelivery base = deliveryMapper.selectById(baselineId);
            if (base == null) throw new BusinessException(404, "基线交付不存在：" + baselineId);
            baseline = new ArrayList<>();
            for (GenVisualFrame bf : framesOf(baselineId)) {
                baseline.add(new FrameSequencer.Frame(bf.getFrameNo(), bf.getPage(), bf.getDescription(), bf.getFrameDigest()));
            }
        }

        FrameSequencer.RenderResult r;
        try {
            r = FrameSequencer.render(steps, seed, baseline, true);
        } catch (IllegalArgumentException e) {
            throw new BusinessException(400, e.getMessage());
        }

        int threshold = dto.getDiffThreshold() == null ? 0 : Math.max(0, Math.min(100, dto.getDiffThreshold()));
        double diffPct = r.frames().isEmpty() ? 0 : r.diffFrames() * 100.0 / r.frames().size();
        boolean pass = diffPct <= threshold;

        GenVisualDelivery d = new GenVisualDelivery();
        d.setProjectId(dto.getProjectId() == null ? 0L : dto.getProjectId());
        d.setTitle(dto.getTitle());
        d.setStepCount(r.frames().size());
        d.setManifestDigest(r.manifestDigest());
        d.setSignature(r.signature().signature());
        d.setBaselineId(baselineId);
        d.setDiffFrames(r.diffFrames());
        d.setDiffThreshold(threshold);
        d.setReproducible(r.reproducible() ? 1 : 0);
        d.setVerifyOk(FrameSequencer.verify(r.manifestDigest(), d.getSignature()) ? 1 : 0);
        d.setVerdict(pass && d.getVerifyOk() == 1 && r.reproducible() ? GenVisualDelivery.VERDICT_PASS : GenVisualDelivery.VERDICT_FAIL);
        d.setCostMs((int) ((System.nanoTime() - t0) / 1_000_000));
        deliveryMapper.insert(d);

        // 落帧：基线摘要与差异标记
        for (int i = 0; i < r.frames().size(); i++) {
            FrameSequencer.Frame f = r.frames().get(i);
            GenVisualFrame row = new GenVisualFrame();
            row.setDeliveryId(d.getId());
            row.setFrameNo(f.frameNo());
            row.setPage(f.page());
            row.setDescription(f.description());
            row.setFrameDigest(f.digest());
            if (baseline != null && f.frameNo() <= baseline.size()) {
                row.setBaselineDigest(baseline.get(f.frameNo() - 1).digest());
            }
            final int no = f.frameNo();
            row.setDiff(r.diffs().stream().anyMatch(diff -> diff.frameNo() == no) ? 1 : 0);
            frameMapper.insert(row);
        }

        VisualRenderVO vo = new VisualRenderVO();
        vo.setDeliveryId(d.getId());
        vo.setTitle(d.getTitle());
        vo.setFrameCount(r.frames().size());
        vo.setManifestDigest(r.manifestDigest());
        vo.setSignature(r.signature().signature());
        vo.setDiffFrames(r.diffFrames());
        vo.setReproducible(r.reproducible());
        vo.setVerifyOk(d.getVerifyOk() == 1);
        vo.setVerdict(d.getVerdict());
        List<VisualRenderVO.FrameVO> fvs = new ArrayList<>();
        for (GenVisualFrame row : framesOf(d.getId())) {
            VisualRenderVO.FrameVO fv = new VisualRenderVO.FrameVO();
            fv.setFrameNo(row.getFrameNo()); fv.setPage(row.getPage()); fv.setDescription(row.getDescription());
            fv.setDigest(row.getFrameDigest()); fv.setBaselineDigest(row.getBaselineDigest()); fv.setDiff(row.getDiff());
            fvs.add(fv);
        }
        vo.setFrames(fvs);
        List<VisualRenderVO.DiffVO> dvs = new ArrayList<>();
        for (FrameSequencer.Diff diff : r.diffs()) {
            VisualRenderVO.DiffVO dv = new VisualRenderVO.DiffVO();
            dv.setFrameNo(diff.frameNo()); dv.setBaselineDigest(diff.baselineDigest()); dv.setCurrentDigest(diff.currentDigest());
            dvs.add(dv);
        }
        vo.setDiffs(dvs);
        return vo;
    }

    @Override
    public VisualVerifyVO verify(VisualVerifyDTO dto) {
        GenVisualDelivery d = deliveryMapper.selectById(dto.getDeliveryId());
        if (d == null) throw new BusinessException(404, "交付不存在：" + dto.getDeliveryId());
        String recomputed = "SHA-256:" + d.getManifestDigest();
        boolean ok = FrameSequencer.verify(d.getManifestDigest(), d.getSignature());
        VisualVerifyVO vo = new VisualVerifyVO();
        vo.setDeliveryId(d.getId());
        vo.setManifestDigest(d.getManifestDigest());
        vo.setStoredSignature(d.getSignature());
        vo.setRecomputedSignature(recomputed);
        vo.setVerifyOk(ok);
        vo.setMessage(ok ? "验签通过：重算签名与存储签名一致" : "验签失败：签名与清单摘要不匹配");
        return vo;
    }

    @Override
    public GenVisualDelivery detail(Long id) {
        GenVisualDelivery d = deliveryMapper.selectById(id);
        if (d == null) throw new BusinessException(404, "交付不存在：" + id);
        return d;
    }

    @Override
    public List<GenVisualFrame> frames(Long deliveryId) {
        return framesOf(deliveryId);
    }

    @Override
    public Page<GenVisualDelivery> deliveriesPage(VisualDeliveryPageDTO dto) {
        int pageNum = dto.getPageNum() == null || dto.getPageNum() < 1 ? 1 : dto.getPageNum();
        int pageSize = dto.getPageSize() == null || dto.getPageSize() < 1 ? 10 : Math.min(dto.getPageSize(), 200);
        LambdaQueryWrapper<GenVisualDelivery> q = new LambdaQueryWrapper<>();
        if (dto.getVerdict() != null && !dto.getVerdict().isBlank()) q.eq(GenVisualDelivery::getVerdict, dto.getVerdict());
        q.orderByDesc(GenVisualDelivery::getCreateTime);
        return deliveryMapper.selectPage(new Page<>(pageNum, pageSize), q);
    }

    @Override
    public VisualSummaryVO summary() {
        VisualSummaryVO vo = new VisualSummaryVO();
        List<GenVisualDelivery> all = deliveryMapper.selectList(null);
        vo.setDeliveryTotal((long) all.size());
        long pass = 0, fail = 0, repro = 0, verify = 0, diff = 0;
        for (GenVisualDelivery d : all) {
            if (GenVisualDelivery.VERDICT_PASS.equals(d.getVerdict())) pass++; else fail++;
            if (d.getReproducible() != null && d.getReproducible() == 1) repro++;
            if (d.getVerifyOk() != null && d.getVerifyOk() == 1) verify++;
            if (d.getDiffFrames() != null) diff += d.getDiffFrames();
        }
        vo.setPassCount(pass); vo.setFailCount(fail); vo.setReproducibleCount(repro);
        vo.setVerifyOkCount(verify); vo.setDiffFrameTotal(diff);
        return vo;
    }

    private List<GenVisualFrame> framesOf(Long deliveryId) {
        return frameMapper.selectList(new LambdaQueryWrapper<GenVisualFrame>()
                .eq(GenVisualFrame::getDeliveryId, deliveryId)
                .orderByAsc(GenVisualFrame::getFrameNo));
    }
}
