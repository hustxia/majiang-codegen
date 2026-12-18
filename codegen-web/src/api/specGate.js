import request from '@/utils/request'

// V10.3 Spec-First 工作台：工件放行看板 + 人为卡点

export function getGateStatus(projectId) {
  return request({ url: '/gen/spec/gate/status', method: 'get', params: { projectId } })
}

export function getGateConfig(projectId) {
  return request({ url: '/gen/spec/gate/config', method: 'get', params: { projectId } })
}

export function saveGateConfig(data) {
  return request({ url: '/gen/spec/gate/config/save', method: 'post', data })
}
