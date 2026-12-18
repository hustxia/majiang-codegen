package com.codegen.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.codegen.dto.MemoryAuditPageDTO;
import com.codegen.dto.MemoryPolicySaveDTO;
import com.codegen.dto.MemoryPurgeDTO;
import com.codegen.dto.MemoryVerifyDTO;
import com.codegen.vo.MemoryAuditVO;
import com.codegen.vo.MemoryGovernanceSummaryVO;
import com.codegen.vo.MemoryPolicyVO;
import com.codegen.vo.MemoryPurgeResultVO;
import com.codegen.vo.MemoryWhitelistCheckVO;

import java.util.List;

/**
 * V10.6 可治理记忆层：写入白名单 / 凭据拦截 / 可验证清理 / 审计日志。
 *
 * <p>同时作为 {@code MemoryServiceImpl} 的可选治理钩子：guardWrite / isSourceAllowed / scanSensitive / audit。
 */
public interface MemoryGovernanceService {

    List<MemoryPolicyVO> policies(Long projectId);

    MemoryPolicyVO savePolicy(MemoryPolicySaveDTO dto);

    /** 清除项目级覆盖行，恢复全局判定（仅 projectId &gt; 0） */
    MemoryPolicyVO resetPolicy(Long projectId, String sourceType);

    MemoryWhitelistCheckVO check(Long projectId, String sourceType);

    Page<MemoryAuditVO> auditPage(MemoryAuditPageDTO dto);

    MemoryGovernanceSummaryVO summary(Long projectId);

    MemoryPurgeResultVO purge(MemoryPurgeDTO dto);

    MemoryPurgeResultVO verify(MemoryVerifyDTO dto);

    // ------------------------------------------------------ 记忆写入/读取钩子

    /** 该来源在项目中是否被白名单允许（未知来源=false） */
    boolean isSourceAllowed(Long projectId, String sourceType);

    /** 凭据扫描（供捕获逐条预检） */
    String scanSensitive(String text);

    /** 写前守护：白名单 + 凭据扫描；拒绝时写 DENY 审计并抛 403 */
    void guardWrite(Long projectId, String sourceType, String text);

    /** 记一条审计（写入 / 读取 / 拒绝 / 清理） */
    void audit(Long projectId, String action, String targetType, String targetId,
               String sourceType, String result, String detail);
}
