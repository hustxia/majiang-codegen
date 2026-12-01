import request from '@/utils/request'

/**
 * V7.30 M3.2 本地模型路由与降本（V9.34）。
 * 后端 ModelRouteController（/gen/model-route），统一响应 {code,msg,data}，页面取 res.data。
 * apiKey 后端恒不回显；Long 主键字符串化。
 */

export function providerPage(data) {
  return request({ url: '/gen/model-route/provider/page', method: 'post', data })
}

export function saveProvider(data) {
  return request({ url: '/gen/model-route/provider', method: 'post', data })
}

export function updateProvider(id, data) {
  return request({ url: '/gen/model-route/provider/' + id, method: 'put', data })
}

export function toggleProvider(id, enabled) {
  return request({ url: '/gen/model-route/provider/' + id + '/toggle?enabled=' + enabled, method: 'post' })
}

export function healthProvider(id) {
  return request({ url: '/gen/model-route/provider/' + id + '/health', method: 'post' })
}

export function policyPage(data) {
  return request({ url: '/gen/model-route/policy/page', method: 'post', data })
}

export function savePolicy(data) {
  return request({ url: '/gen/model-route/policy', method: 'post', data })
}

export function decide(data) {
  return request({ url: '/gen/model-route/decide', method: 'post', data })
}

export function logPage(data) {
  return request({ url: '/gen/model-route/log/page', method: 'post', data })
}

export function dashboard() {
  return request({ url: '/gen/model-route/dashboard', method: 'get' })
}
