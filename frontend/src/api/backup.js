import request from './request'

export function getBackupRecords() {
  return request.get('/api/backup/records')
}

export function importBackup(file) {
  const formData = new FormData()
  formData.append('file', file)
  return request.post('/api/backup/import', formData, {
    headers: {
      'Content-Type': 'multipart/form-data',
    },
  })
}

