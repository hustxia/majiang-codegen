import request from '@/utils/request'

/** V10.7 上下文工程：token 瘦身 + 规范热注入 */
export function listSnippets(scene) {
  return request({ url: '/gen/context/snippets', method: 'get', params: { scene } })
}

export function saveSnippet(data) {
  return request({ url: '/gen/context/snippets/save', method: 'post', data })
}

export function compactContext(data) {
  return request({ url: '/gen/context/compact', method: 'post', data })
}

export function injectSpec(data) {
  return request({ url: '/gen/context/inject', method: 'post', data })
}

export function contextLogs(data) {
  return request({ url: '/gen/context/logs/page', method: 'post', data })
}

export function contextSummary() {
  return request({ url: '/gen/context/summary', method: 'get' })
}
