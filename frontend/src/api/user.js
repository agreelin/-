import request from './request'

export function getUserInfo() {
  return request.get('/api/user/info')
}

export function updateUserInfo(data) {
  return request.put('/api/user/info', data)
}

export function updateUserPassword(data) {
  return request.put('/api/user/password', data)
}

export function updateAiShortcut(data) {
  return request.put('/api/user/ai-shortcut', data)
}

export function uploadUserAvatar(file) {
  const formData = new FormData()
  formData.append('file', file)
  return request.post('/api/user/avatar', formData, {
    headers: {
      'Content-Type': 'multipart/form-data',
    },
  })
}
