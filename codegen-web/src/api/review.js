import request from '@/utils/request'

// V10.4 生成物审查左移：行级审查注释 + 误报推翻反馈 + 置信度阈值回填闭环

export function getReviewSummary() {
  return request({ url: '/gen/review/summary', method: 'get' })
}

export function getReviewRuleStats() {
  return request({ url: '/gen/review/rule-stats', method: 'get' })
}

export function submitReviewFeedback(data) {
  return request({ url: '/gen/review/feedback', method: 'post', data })
}

export function getReviewFeedbackPage(data) {
  return request({ url: '/gen/review/feedback/page', method: 'post', data })
}

export function getReviewAnnotation(reportId) {
  return request({ url: `/gen/review/annotation/${reportId}`, method: 'get' })
}

export function getReviewReports(limit = 20) {
  return request({ url: '/gen/review/reports', method: 'get', params: { limit } })
}
