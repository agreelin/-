import request from './request'

export function getProviderTemplates() {
  return request.get('/api/ai/providers/templates')
}

export function getProviderConfigs() {
  return request.get('/api/ai/providers/configs')
}

export function addProviderConfig(data) {
  return request.post('/api/ai/providers/configs', data)
}

export function updateProviderConfig(id, data) {
  return request.put(`/api/ai/providers/configs/${id}`, data)
}

export function deleteProviderConfig(id) {
  return request.delete(`/api/ai/providers/configs/${id}`)
}

export function setDefaultProviderConfig(id) {
  return request.put(`/api/ai/providers/configs/${id}/default`)
}

export function testProviderConfig(id) {
  return request.post(`/api/ai/providers/configs/${id}/test`)
}

