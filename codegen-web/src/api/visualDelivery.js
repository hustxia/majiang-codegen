import request from '@/utils/request'

/** V10.9 视觉交付流水线 */
export function renderVisual(data) {
  return request({ url: '/gen/visual/render', method: 'post', data })
}

export function verifyVisual(data) {
  return request({ url: '/gen/visual/verify', method: 'post', data })
}

export function visualDelivery(id) {
  return request({ url: '/gen/visual/delivery/' + id, method: 'get' })
}

export function visualFrames(id) {
  return request({ url: '/gen/visual/delivery/' + id + '/frames', method: 'get' })
}

export function visualDeliveries(data) {
  return request({ url: '/gen/visual/deliveries/page', method: 'post', data })
}

export function visualSummary() {
  return request({ url: '/gen/visual/summary', method: 'get' })
}
