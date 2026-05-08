import request from './request'

export function login(data) {
  return request.post('/api/auth/login', data)
}

export function register(data) {
  return request.post('/api/auth/register', data)
}

export function sendRegisterEmailCode(email) {
  return request.post('/api/auth/email-code/send', { email })
}
