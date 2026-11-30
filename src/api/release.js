import request from '@/utils/request'

/**
 * V9.30 W13 集成发布全链路联调：门禁→巡检→签名三卡点编排。
 * 后端 ReleaseController（/gen/release），统一响应 {code,msg,data}，
 * 拦截器返回整包 body，页面取值一律 res.data。雪花 ID 字符串化。
 */

// F-02 创建链
export function createChain(data) {
  return request({ url: '/gen/release', method: 'post', data })
}

// F-06 链分页
export function chainPage(data) {
  return request({ url: '/gen/release/page', method: 'post', data })
}

// F-06 链详情（含三卡点摘要）
export function chainDetail(id) {
  return request({ url: '/gen/release/' + id, method: 'get' })
}

// F-03 门禁卡点（tableIds 可空，用链上清单）
export function runGate(id, data) {
  return request({ url: '/gen/release/' + id + '/gate', method: 'post', data: data || {} })
}

// F-04 巡检卡点（taskId 或 task 新建参数二选一）
export function runInspect(id, data) {
  return request({ url: '/gen/release/' + id + '/inspect', method: 'post', data: data || {} })
}

// F-05 签名卡点（conclusion: PASS/REJECT）
export function signChain(id, data) {
  return request({ url: '/gen/release/' + id + '/sign', method: 'post', data })
}

// F-06 汇总
export function releaseOverview(projectId) {
  return request({ url: '/gen/release/overview', method: 'get', params: { projectId } })
}
