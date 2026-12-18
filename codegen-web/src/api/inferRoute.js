import request from '@/utils/request'

/** V10.8 云边分层推理路由 */
export function inferPolicies() {
  return request({ url: '/gen/infer/policies', method: 'get' })
}

export function saveInferPolicy(data) {
  return request({ url: '/gen/infer/policies/save', method: 'post', data })
}

export function inferRoute(data) {
  return request({ url: '/gen/infer/route', method: 'post', data })
}

export function inferLogs(data) {
  return request({ url: '/gen/infer/logs/page', method: 'post', data })
}

export function inferSummary() {
  return request({ url: '/gen/infer/summary', method: 'get' })
}
