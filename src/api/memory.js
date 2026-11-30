import request from '@/utils/request'

/**
 * V7.30 M3.1 跨会话生成记忆（V9.32）。
 * 后端 MemoryController（/gen/memory），统一响应 {code,msg,data}，
 * 拦截器返回整包 body，页面取值一律 res.data。Long 主键字符串化。
 */

export function memoryPage(data) {
  return request({ url: '/gen/memory/page', method: 'post', data })
}

export function memoryOverview(projectId) {
  return request({ url: '/gen/memory/overview', method: 'get', params: { projectId } })
}

export function memoryDetail(id) {
  return request({ url: '/gen/memory/' + id, method: 'get' })
}

export function createMemory(data) {
  return request({ url: '/gen/memory', method: 'post', data })
}

export function updateMemory(id, data) {
  return request({ url: '/gen/memory/' + id, method: 'put', data })
}

export function toggleMemory(id, status) {
  return request({ url: '/gen/memory/' + id + '/toggle', method: 'post', data: { status } })
}

export function deleteMemory(id) {
  return request({ url: '/gen/memory/' + id, method: 'delete' })
}

export function captureMemory(projectId) {
  return request({ url: '/gen/memory/capture', method: 'post', data: { projectId } })
}

export function recallMemory(data) {
  return request({ url: '/gen/memory/recall', method: 'post', data })
}

export function recallLogPage(data) {
  return request({ url: '/gen/memory/recall-log/page', method: 'post', data })
}
