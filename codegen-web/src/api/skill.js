import request from '@/utils/request'

export function getSkillPage(data) {
  return request({ url: '/gen/skill/page', method: 'post', data })
}

export function getSkillDetail(code) {
  return request({ url: `/gen/skill/detail/${code}`, method: 'get' })
}

export function refreshSkills() {
  return request({ url: '/gen/skill/refresh', method: 'post' })
}
