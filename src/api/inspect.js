import request from '@/utils/request'

/**
 * V9.29 M2.4 截图验收与视觉回归。
 * 后端 InspectController（/gen/inspect），统一响应 {code,msg,data}，
 * 拦截器返回整包 body，页面取值一律 res.data。雪花 ID 字符串化。
 */

// F-05 任务分页
export function taskPage(data) {
  return request({ url: '/gen/inspect/task/page', method: 'post', data })
}

// F-01 创建任务
export function createTask(data) {
  return request({ url: '/gen/inspect/task', method: 'post', data })
}

// 任务详情
export function getTask(id) {
  return request({ url: '/gen/inspect/task/' + id, method: 'get' })
}

// F-02 触发巡检（dryRun 可选）
export function runTask(id, data) {
  return request({ url: '/gen/inspect/task/' + id + '/run', method: 'post', data: data || {} })
}

// F-05 页面结果分页
export function pagePage(data) {
  return request({ url: '/gen/inspect/page/page', method: 'post', data })
}

// F-04 设为视觉基线
export function setBaseline(data) {
  return request({ url: '/gen/inspect/baseline', method: 'post', data })
}

// F-06 验收签名
export function signTask(data) {
  return request({ url: '/gen/inspect/signature', method: 'post', data })
}

// F-05 看板概览
export function inspectOverview(projectId) {
  return request({ url: '/gen/inspect/overview', method: 'get', params: { projectId } })
}
