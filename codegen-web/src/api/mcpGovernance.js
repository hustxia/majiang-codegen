import request from '@/utils/request'

// V10.2 MCP 权限治理

export function getPolicies() {
  return request({ url: '/gen/mcp/policies', method: 'get' })
}

export function savePolicy(data) {
  return request({ url: '/gen/mcp/policy/save', method: 'post', data })
}

export function guardCall(data) {
  return request({ url: '/gen/mcp/guard', method: 'post', data })
}

export function getConfirmPage(data) {
  return request({ url: '/gen/mcp/confirm/page', method: 'post', data })
}

export function approveConfirm(id) {
  return request({ url: `/gen/mcp/confirm/${id}/approve`, method: 'post' })
}

export function rejectConfirm(id) {
  return request({ url: `/gen/mcp/confirm/${id}/reject`, method: 'post' })
}
