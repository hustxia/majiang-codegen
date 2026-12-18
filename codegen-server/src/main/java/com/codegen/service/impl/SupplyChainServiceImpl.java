package com.codegen.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.codegen.common.exception.BusinessException;
import com.codegen.dto.SupplyScanDTO;
import com.codegen.dto.SupplyScanPageDTO;
import com.codegen.dto.SupplyWaiveDTO;
import com.codegen.entity.GenSbom;
import com.codegen.entity.GenSbomComponent;
import com.codegen.entity.GenSupplyGate;
import com.codegen.mapper.GenSbomComponentMapper;
import com.codegen.mapper.GenSbomMapper;
import com.codegen.mapper.GenSupplyGateMapper;
import com.codegen.service.SupplyChainService;
import com.codegen.vo.SupplyScanVO;
import com.codegen.vo.SupplySbomVO;
import com.codegen.vo.SupplySummaryVO;
import com.codegen.vo.SupplyWaiveVO;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** V10.10 供应链安全服务实现：SBOM 生成 + 依赖/密钥门禁 + 误报回填 */
@Service
public class SupplyChainServiceImpl implements SupplyChainService {

    private static final ObjectMapper JSON = new ObjectMapper();

    @Autowired private GenSbomMapper sbomMapper;
    @Autowired private GenSbomComponentMapper compMapper;
    @Autowired private GenSupplyGateMapper gateMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SupplyScanVO scan(SupplyScanDTO dto) {
        long t0 = System.nanoTime();
        List<SbomBuilder.Dep> deps = new ArrayList<>();
        for (SupplyScanDTO.DepDTO d : dto.getDeps()) {
            deps.add(new SbomBuilder.Dep(d.getName(), d.getVersion()));
        }
        SbomBuilder.Result sbom = SbomBuilder.build(deps, DependencyGate::riskOf);

        List<DependencyGate.Snippet> snippets = new ArrayList<>();
        if (dto.getCodeSnippets() != null) {
            for (SupplyScanDTO.SnippetDTO s : dto.getCodeSnippets()) {
                snippets.add(new DependencyGate.Snippet(s.getFile(), s.getLine() == null ? 0 : s.getLine(), s.getText()));
            }
        }
        Set<String> waived = dto.getWaiveIds() == null ? Set.of() : new LinkedHashSet<>(dto.getWaiveIds());
        DependencyGate.Result gate = DependencyGate.scan(deps, snippets, waived);

        // 落 SBOM
        GenSbom sb = new GenSbom();
        sb.setProjectId(dto.getProjectId() == null ? 0L : dto.getProjectId());
        sb.setProjectName(dto.getProjectName() == null ? "" : dto.getProjectName());
        sb.setFormat("CUSTOM-JSON");
        sb.setComponentCnt(sbom.components().size());
        sb.setDigest(sbom.digest());
        sbomMapper.insert(sb);
        for (SbomBuilder.Component c : sbom.components()) {
            GenSbomComponent row = new GenSbomComponent();
            row.setSbomId(sb.getId());
            row.setName(c.name()); row.setVersion(c.version()); row.setPurl(c.purl());
            row.setLicense(c.license()); row.setRisk(c.risk());
            compMapper.insert(row);
        }

        // 落门禁
        GenSupplyGate g = new GenSupplyGate();
        g.setProjectId(sb.getProjectId()); g.setProjectName(sb.getProjectName());
        g.setComponentCnt(sbom.components().size());
        g.setSbomId(sb.getId());
        g.setVulnCritical(gate.vulnCritical()); g.setVulnHigh(gate.vulnHigh()); g.setVulnWarn(gate.vulnWarn());
        g.setSecretHits(gate.secretHits()); g.setWaivedCount(countWaived(gate.findings()));
        g.setVerdict(gate.verdict());
        g.setFindingsJson(DependencyGate.toJson(gate.findings()));
        g.setCostMs((int) ((System.nanoTime() - t0) / 1_000_000));
        gateMapper.insert(g);

        // 回填 SBOM.scan_id
        sb.setScanId(g.getId());
        sbomMapper.updateById(sb);

        SupplyScanVO vo = new SupplyScanVO();
        vo.setScanId(g.getId()); vo.setSbomId(sb.getId()); vo.setProjectName(sb.getProjectName());
        vo.setComponentCount(sbom.components().size()); vo.setCoveragePct(sbom.coveragePct());
        vo.setSbomDigest(sbom.digest());
        vo.setVulnCritical(gate.vulnCritical()); vo.setVulnHigh(gate.vulnHigh()); vo.setVulnWarn(gate.vulnWarn());
        vo.setSecretHits(gate.secretHits()); vo.setWaivedCount(g.getWaivedCount()); vo.setVerdict(gate.verdict());
        List<SupplyScanVO.ComponentVO> cvs = new ArrayList<>();
        for (SbomBuilder.Component c : sbom.components()) {
            SupplyScanVO.ComponentVO cv = new SupplyScanVO.ComponentVO();
            cv.setName(c.name()); cv.setVersion(c.version()); cv.setPurl(c.purl()); cv.setRisk(c.risk());
            cvs.add(cv);
        }
        vo.setComponents(cvs);
        vo.setFindings(toFindingVOs(gate.findings()));
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SupplyWaiveVO waive(SupplyWaiveDTO dto) {
        long scanId;
        try { scanId = Long.parseLong(dto.getScanId()); }
        catch (NumberFormatException e) { throw new BusinessException(400, "scanId 非法：" + dto.getScanId()); }
        GenSupplyGate g = gateMapper.selectById(scanId);
        if (g == null) throw new BusinessException(404, "扫描不存在：" + scanId);

        List<DependencyGate.Finding> findings;
        try {
            findings = JSON.readValue(g.getFindingsJson(),
                    JSON.getTypeFactory().constructCollectionType(List.class, DependencyGate.Finding.class));
        } catch (Exception e) {
            throw new IllegalStateException("解析发现明细失败", e);
        }
        boolean found = false;
        List<DependencyGate.Finding> updated = new ArrayList<>();
        for (DependencyGate.Finding f : findings) {
            if (!found && dto.getFindingKey().equals(DependencyGate.findingKey(f))) {
                updated.add(new DependencyGate.Finding(f.type(), f.name(), f.severity(), f.cve(),
                        f.location(), f.title(), "WAIVED"));
                found = true;
            } else {
                updated.add(f);
            }
        }
        if (!found) throw new BusinessException(404, "发现不存在：" + dto.getFindingKey());

        // 按剩余 OPEN 发现重算计数与结论
        int critical = 0, high = 0, warn = 0, secrets = 0, waived = 0;
        for (DependencyGate.Finding f : updated) {
            if ("WAIVED".equals(f.status())) { waived++; continue; }
            if ("SECRET".equals(f.type())) { secrets++; continue; }
            switch (f.severity()) {
                case "CRITICAL" -> critical++;
                case "HIGH" -> high++;
                default -> warn++;
            }
        }
        String verdict = (critical > 0 || high > 0 || secrets > 0) ? GenSupplyGate.V_BLOCK
                : (warn > 0 ? GenSupplyGate.V_WARN : GenSupplyGate.V_PASS);
        g.setVulnCritical(critical); g.setVulnHigh(high); g.setVulnWarn(warn);
        g.setSecretHits(secrets); g.setWaivedCount(waived); g.setVerdict(verdict);
        try { g.setFindingsJson(DependencyGate.toJson(updated)); }
        catch (Exception ignored) {}
        gateMapper.updateById(g);

        SupplyWaiveVO vo = new SupplyWaiveVO();
        vo.setScanId(scanId); vo.setFindingKey(dto.getFindingKey()); vo.setReason(dto.getReason());
        vo.setStatus("WAIVED"); vo.setNewVerdict(verdict);
        vo.setMessage("申诉已回填，重算结论：" + verdict);
        return vo;
    }

    @Override
    public SupplySbomVO sbom(Long sbomId) {
        GenSbom sb = sbomMapper.selectById(sbomId);
        if (sb == null) throw new BusinessException(404, "SBOM 不存在：" + sbomId);
        SupplySbomVO vo = new SupplySbomVO();
        vo.setSbomId(sb.getId()); vo.setProjectName(sb.getProjectName()); vo.setFormat(sb.getFormat());
        vo.setComponentCnt(sb.getComponentCnt()); vo.setDigest(sb.getDigest());
        List<SupplySbomVO.Comp> comps = new ArrayList<>();
        for (GenSbomComponent c : compMapper.selectList(new LambdaQueryWrapper<GenSbomComponent>()
                .eq(GenSbomComponent::getSbomId, sbomId).orderByAsc(GenSbomComponent::getId))) {
            SupplySbomVO.Comp cc = new SupplySbomVO.Comp();
            cc.setName(c.getName()); cc.setVersion(c.getVersion()); cc.setPurl(c.getPurl());
            cc.setLicense(c.getLicense()); cc.setRisk(c.getRisk());
            comps.add(cc);
        }
        vo.setComponents(comps);
        return vo;
    }

    @Override
    public Page<GenSupplyGate> scansPage(SupplyScanPageDTO dto) {
        int pageNum = dto.getPageNum() == null || dto.getPageNum() < 1 ? 1 : dto.getPageNum();
        int pageSize = dto.getPageSize() == null || dto.getPageSize() < 1 ? 10 : Math.min(dto.getPageSize(), 200);
        LambdaQueryWrapper<GenSupplyGate> q = new LambdaQueryWrapper<>();
        if (dto.getVerdict() != null && !dto.getVerdict().isBlank()) q.eq(GenSupplyGate::getVerdict, dto.getVerdict());
        q.orderByDesc(GenSupplyGate::getCreateTime);
        return gateMapper.selectPage(new Page<>(pageNum, pageSize), q);
    }

    @Override
    public SupplySummaryVO summary() {
        SupplySummaryVO vo = new SupplySummaryVO();
        List<GenSupplyGate> gates = gateMapper.selectList(null);
        vo.setScanTotal((long) gates.size());
        long pass = 0, warn = 0, block = 0, crit = 0, secret = 0, waived = 0;
        for (GenSupplyGate g : gates) {
            if (GenSupplyGate.V_PASS.equals(g.getVerdict())) pass++;
            else if (GenSupplyGate.V_WARN.equals(g.getVerdict())) warn++;
            else if (GenSupplyGate.V_BLOCK.equals(g.getVerdict())) block++;
            if (g.getVulnCritical() != null) crit += g.getVulnCritical();
            if (g.getSecretHits() != null) secret += g.getSecretHits();
            if (g.getWaivedCount() != null) waived += g.getWaivedCount();
        }
        vo.setPassCount(pass); vo.setWarnCount(warn); vo.setBlockCount(block);
        vo.setCriticalCount(crit); vo.setSecretHitTotal(secret); vo.setWaivedTotal(waived);
        Long sbomCount = sbomMapper.selectCount(null);
        vo.setSbomTotal(sbomCount == null ? 0L : sbomCount);
        if (!gates.isEmpty()) {
            vo.setSbomCoveragePct(100.0); // 每次扫描均生成 SBOM（scan() 内强制），覆盖率 100%
        }
        return vo;
    }

    private static int countWaived(List<DependencyGate.Finding> findings) {
        int n = 0;
        for (DependencyGate.Finding f : findings) if ("WAIVED".equals(f.status())) n++;
        return n;
    }

    private static List<SupplyScanVO.FindingVO> toFindingVOs(List<DependencyGate.Finding> findings) {
        List<SupplyScanVO.FindingVO> vos = new ArrayList<>();
        for (DependencyGate.Finding f : findings) {
            SupplyScanVO.FindingVO v = new SupplyScanVO.FindingVO();
            v.setType(f.type()); v.setName(f.name()); v.setSeverity(f.severity()); v.setCve(f.cve());
            v.setLocation(f.location()); v.setTitle(f.title()); v.setStatus(f.status());
            v.setKey(DependencyGate.findingKey(f));
            vos.add(v);
        }
        return vos;
    }
}
