import request from '@/utils/request'

/**
 * V9.28 M2.3 枚举与关联后处理引擎。
 * 后端 PolishController（/gen/polish），统一响应 {code,msg,data}，
 * 拦截器返回整包 body，页面取值一律 res.data。雪花 ID 字符串化。
 */

// F-03 候选分页
export function candidatePage(data) {
  return request({ url: '/gen/polish/candidate/page', method: 'post', data })
}

// F-01/F-02 扫描候选
export function scanCandidates(data) {
  return request({ url: '/gen/polish/candidate/scan', method: 'post', data })
}

// F-04 应用同步（dryRun 默认 true）
export function applyPolish(data) {
  return request({ url: '/gen/polish/apply', method: 'post', data })
}

// F-06 手动纠正
export function correctCandidate(data) {
  return request({ url: '/gen/polish/candidate/correct', method: 'put', data })
}

// F-05 命中度统计
export function polishMetric(projectId) {
  return request({ url: '/gen/polish/metric', method: 'get', params: { projectId } })
}

// F-07 同步留痕分页
export function syncLogPage(data) {
  return request({ url: '/gen/polish/sync-log/page', method: 'post', data })
}

// 阈值（前端标红用）
export function polishThresholds() {
  return request({ url: '/gen/polish/thresholds', method: 'get' })
}

// 质量看板：枚举/关联总数、命中、命中率、误判、待人工（后端计算，前端直接渲染）
export function polishDashboard(projectId) {
  return request({ url: '/gen/polish/dashboard', method: 'get', params: { projectId } })
}

// 转人工：保持待处理，不写字段元数据
export function markManual(id) {
  return request({ url: `/gen/polish/items/${id}/manual`, method: 'post' })
}

// 标记误判：仅未应用项可标记
export function markFalsePositive(id) {
  return request({ url: `/gen/polish/items/${id}/false-positive`, method: 'post' })
}

// 规则列表
export function ruleList(projectId) {
  return request({ url: '/gen/polish/rules', method: 'get', params: { projectId } })
}

// 规则新增/修改
export function saveRule(data) {
  return request({ url: '/gen/polish/rule/save', method: 'post', data })
}

// 规则启用/停用
export function toggleRule(id) {
  return request({ url: `/gen/polish/rule/${id}/toggle`, method: 'post' })
}
