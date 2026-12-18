import request from '@/utils/request'

/**
 * V10.6 可治理记忆层：白名单 / 校验 / 清理验证 / 审计 / 总览。
 * 后端 MemoryGovernanceController（/gen/memory/governance），统一响应 {code,msg,data}，
 * 拦截器返回整包 body，页面取值一律 res.data。Long 主键字符串化。
 */

export function memoryPolicies(projectId) {
  return request({ url: '/gen/memory/governance/policies', method: 'get', params: { projectId } })
}

export function saveMemoryPolicy(data) {
  return request({ url: '/gen/memory/governance/policies', method: 'post', data })
}

export function resetMemoryPolicy(projectId, sourceType) {
  return request({ url: '/gen/memory/governance/policies', method: 'delete', params: { projectId, sourceType } })
}

export function checkMemoryWhitelist(projectId, sourceType) {
  return request({ url: '/gen/memory/governance/whitelist/check', method: 'get', params: { projectId, sourceType } })
}

export function memoryAuditPage(data) {
  return request({ url: '/gen/memory/governance/audit/page', method: 'post', data })
}

export function memoryGovernanceSummary(projectId) {
  return request({ url: '/gen/memory/governance/summary', method: 'get', params: { projectId } })
}

export function purgeMemory(data) {
  return request({ url: '/gen/memory/governance/purge', method: 'post', data })
}

export function verifyMemoryClear(data) {
  return request({ url: '/gen/memory/governance/verify', method: 'post', data })
}
