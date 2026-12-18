package com.codegen.controller;

import com.codegen.common.result.Result;
import com.codegen.dto.ReleaseChainCreateDTO;
import com.codegen.dto.ReleaseInspectDTO;
import com.codegen.dto.ReleasePageDTO;
import com.codegen.dto.ReleaseSignDTO;
import com.codegen.service.ReleaseChainService;
import com.codegen.vo.GenQualityGateVO;
import com.codegen.vo.ReleaseChainVO;
import com.codegen.vo.ReleaseOverviewVO;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 集成发布全链路联调（V4.30 W13 / V9.30）。
 *
 * <p>门禁→巡检→签名三卡点编排入口；业务转发 QualityGateService / InspectService。
 */
@RestController
@RequestMapping("/gen/release")
public class ReleaseController {

    @Autowired
    private ReleaseChainService releaseChainService;

    /** F-02 创建链（雪花 ID 字符串化下发，防 JS 精度丢失） */
    @PostMapping
    public Result<String> create(@RequestBody @Valid ReleaseChainCreateDTO dto) {
        return Result.ok(String.valueOf(releaseChainService.create(dto)));
    }

    /** F-06 链分页 */
    @PostMapping("/page")
    public Result<com.baomidou.mybatisplus.extension.plugins.pagination.Page<ReleaseChainVO>> page(
            @RequestBody @Valid ReleasePageDTO dto) {
        return Result.ok(releaseChainService.page(dto));
    }

    /** F-06 链详情（含三卡点摘要） */
    @GetMapping("/{id}")
    public Result<ReleaseChainVO> detail(@PathVariable("id") Long id) {
        return Result.ok(releaseChainService.detail(id));
    }

    /** F-03 门禁卡点 */
    @PostMapping("/{id}/gate")
    public Result<Map<String, Object>> runGate(@PathVariable("id") Long id,
                                               @RequestBody(required = false) Map<String, List<Long>> body) {
        List<Long> tableIds = body == null ? null : body.get("tableIds");
        GenQualityGateVO gate = releaseChainService.runGate(id, tableIds);
        ReleaseChainVO chain = releaseChainService.detail(id);
        Map<String, Object> data = new java.util.HashMap<>();
        data.put("gate", gate);
        data.put("chain", chain);
        return Result.ok(data);
    }

    /** F-04 巡检卡点 */
    @PostMapping("/{id}/inspect")
    public Result<Map<String, Object>> runInspect(@PathVariable("id") Long id,
                                                  @RequestBody(required = false) ReleaseInspectDTO dto) {
        ReleaseChainVO.InspectSummary summary =
                releaseChainService.runInspect(id, dto == null ? new ReleaseInspectDTO() : dto);
        ReleaseChainVO chain = releaseChainService.detail(id);
        Map<String, Object> data = new java.util.HashMap<>();
        data.put("inspect", summary);
        data.put("chain", chain);
        return Result.ok(data);
    }

    /** F-05 签名卡点（签名 id 字符串化下发） */
    @PostMapping("/{id}/sign")
    public Result<String> sign(@PathVariable("id") Long id, @RequestBody @Valid ReleaseSignDTO dto) {
        return Result.ok(String.valueOf(releaseChainService.sign(id, dto)));
    }

    /** F-06 汇总 */
    @GetMapping("/overview")
    public Result<ReleaseOverviewVO> overview(
            @RequestParam(value = "projectId", required = false) Long projectId) {
        return Result.ok(releaseChainService.overview(projectId));
    }
}
