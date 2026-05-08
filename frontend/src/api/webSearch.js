import request from './request'

export function searchWeb(params) {
  return request.get('/api/web-search', { params })
}
