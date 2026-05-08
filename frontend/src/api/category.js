import request from './request'

export function getCategoryTree() {
  return request.get('/api/categories/tree')
}

export function addCategory(data) {
  return request.post('/api/categories', data)
}

export function updateCategory(id, data) {
  return request.put(`/api/categories/${id}`, data)
}

export function removeCategory(id, force = false) {
  return request.delete(`/api/categories/${id}`, { params: { force } })
}
