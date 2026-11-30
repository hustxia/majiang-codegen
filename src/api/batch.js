import request from '@/utils/request'

/**
 * V9.33 数据批量操作能力包（Batch Operations Pack）。
 * 后端 BatchController（/gen/batch），统一响应 {code,msg,data}，拦截器返回整包 body。
 * 所有 Long 主键在后端已字符串化，前端不做大整数解析。
 */

export function batchPage(data) {
  return request({ url: '/gen/batch/page', method: 'post', data })
}

export function batchOverview() {
  return request({ url: '/gen/batch/overview', method: 'get' })
}

export function batchProgress(batchNo) {
  return request({ url: '/gen/batch/progress', method: 'get', params: { batchNo } })
}

export function batchDetail(batchNo) {
  return request({ url: '/gen/batch/detail', method: 'get', params: { batchNo } })
}

export function batchItems(data) {
  return request({ url: '/gen/batch/items/page', method: 'post', data })
}

export function batchCreate(data) {
  return request({ url: '/gen/batch/create', method: 'post', data })
}

export function batchUpdate(data) {
  return request({ url: '/gen/batch/update', method: 'post', data })
}

export function batchDelete(data) {
  return request({ url: '/gen/batch/delete', method: 'post', data })
}

export function batchImportPreview(data) {
  return request({ url: '/gen/batch/import/preview', method: 'post', data })
}

export function batchImportCommit(data) {
  return request({ url: '/gen/batch/import/commit', method: 'post', data })
}

export function batchTemplate() {
  return request({ url: '/gen/batch/import/template', responseType: 'text' })
}
