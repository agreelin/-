import axios from 'axios'

const adminRequest = axios.create({
  baseURL: '/',
  timeout: 20000,
})

adminRequest.interceptors.request.use((config) => {
  const token = localStorage.getItem('xueji_admin_token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

adminRequest.interceptors.response.use(
  (response) => response.data,
  (error) => Promise.reject(error),
)

export function adminLogin(data) {
  return adminRequest.post('/api/admin/auth/login', data)
}

export function getAdminOverview() {
  return adminRequest.get('/api/admin/overview')
}

export function getAdminUsers(params) {
  return adminRequest.get('/api/admin/users', { params })
}

export function updateAdminUserStatus(id, status) {
  return adminRequest.patch(`/api/admin/users/${id}/status`, { status })
}

export function getAdminOperationLogs(params) {
  return adminRequest.get('/api/admin/operation-logs', { params })
}

export function backupAdminOperationLogs() {
  return adminRequest.post('/api/admin/operation-logs/backup')
}

export function getAdminBackups() {
  return adminRequest.get('/api/admin/backups')
}

export function getAdminBackupDownloadUrl(id) {
  return `/api/admin/backups/${id}/download`
}
