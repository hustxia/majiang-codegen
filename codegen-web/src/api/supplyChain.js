import request from '@/utils/request'

/** V10.10 供应链安全 */
export function supplyScan(data) {
  return request({ url: '/gen/supply/scan', method: 'post', data })
}

export function supplyWaive(data) {
  return request({ url: '/gen/supply/waive', method: 'post', data })
}

export function supplySbom(id) {
  return request({ url: '/gen/supply/sbom/' + id, method: 'get' })
}

export function supplyScans(data) {
  return request({ url: '/gen/supply/scans/page', method: 'post', data })
}

export function supplySummary() {
  return request({ url: '/gen/supply/summary', method: 'get' })
}
