import request from '@/utils/request'

/**
 * V7.30 M3.3 AI 生成工作台（V9.35）。
 * 后端 WorkbenchController（/gen/workbench），统一响应 {code,msg,data}，页面取 res.data。
 * Long 主键字符串化；8 阶段状态机含 3 个人工卡点（护栏/门禁/签名）。
 */

export function createRun(data) {
  return request({ url: '/gen/workbench/run', method: 'post', data })
}

export function runPage(data) {
  return request({ url: '/gen/workbench/run/page', method: 'post', data })
}

export function runDetail(id) {
  return request({ url: '/gen/workbench/run/' + id, method: 'get' })
}

export function startRun(id) {
  return request({ url: '/gen/workbench/run/' + id + '/start', method: 'post' })
}

export function confirmGuardrail(id, remark) {
  return request({ url: '/gen/workbench/run/' + id + '/guardrail/confirm?remark=' + encodeURIComponent(remark || ''), method: 'post' })
}

export function approveGate(id, data) {
  return request({ url: '/gen/workbench/run/' + id + '/gate/approve', method: 'post', data })
}

export function signRun(id, data) {
  return request({ url: '/gen/workbench/run/' + id + '/sign', method: 'post', data })
}

export function stopRun(id) {
  return request({ url: '/gen/workbench/run/' + id + '/stop', method: 'post' })
}

export function commentPage(data) {
  return request({ url: '/gen/workbench/comment/page', method: 'post', data })
}

export function addComment(data) {
  return request({ url: '/gen/workbench/comment', method: 'post', data })
}

export function sendBack(id) {
  return request({ url: '/gen/workbench/comment/' + id + '/send', method: 'post' })
}

export function resolveComment(id) {
  return request({ url: '/gen/workbench/comment/' + id + '/resolve', method: 'post' })
}

export function members() {
  return request({ url: '/gen/workbench/team', method: 'get' })
}

export function dashboard(projectId) {
  return request({ url: '/gen/workbench/dashboard', method: 'get', params: { projectId } })
}

export function license() {
  return request({ url: '/gen/workbench/license', method: 'get' })
}

export function updateLicense(id, data) {
  return request({ url: '/gen/workbench/license/' + id, method: 'put', data })
}

/**
 * V9.37 验收报告导出（签名卡点辅助）
 * 后端打包 ZIP（各阶段 JSON/Markdown + 汇总），返回二进制流。
 */
export function exportReport(id) {
  return request({ url: '/gen/workbench/export/' + id, method: 'get', responseType: 'blob' })
}
