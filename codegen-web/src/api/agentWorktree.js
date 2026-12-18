import request from '@/utils/request'

// V10.5 隔离式多 Agent 编排：4 Writer 各自独立 worktree + 主流程单点收口 + 零 diff 验证

export function getAgentPlan() {
  return request({ url: '/gen/agent/plan', method: 'get' })
}

export function startAgentRun(data) {
  return request({ url: '/gen/agent/run', method: 'post', data })
}

export function mergeAgentRun(id) {
  return request({ url: `/gen/agent/run/${id}/merge`, method: 'post' })
}

export function verifyZeroDiff(data) {
  return request({ url: '/gen/agent/zero-diff', method: 'post', data })
}

export function getAgentRuns(limit = 20) {
  return request({ url: '/gen/agent/runs', method: 'get', params: { limit } })
}

export function getAgentRunDetail(id) {
  return request({ url: `/gen/agent/run/${id}`, method: 'get' })
}

export function getAgentSummary() {
  return request({ url: '/gen/agent/summary', method: 'get' })
}
