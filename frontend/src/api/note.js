import request from './request'

export function getRecentNotes() {
  return request.get('/api/notes/recent')
}

export function getStarredNotes() {
  return request.get('/api/notes/starred')
}

export function getNoteList(params) {
  return request.get('/api/notes', { params })
}

export function getNoteDetail(id) {
  return request.get(`/api/notes/${id}`)
}

export function deleteNote(id) {
  return request.delete(`/api/notes/${id}`)
}

export function getTrashNotes(params) {
  return request.get('/api/notes/trash', { params })
}

export function restoreNote(id) {
  return request.put(`/api/notes/${id}/restore`)
}

export function forceDeleteNote(id) {
  return request.delete(`/api/notes/${id}/force`)
}

export function clearTrashNotes() {
  return request.delete('/api/notes/trash')
}

export function getNoteVersions(id) {
  return request.get(`/api/notes/${id}/versions`)
}

export function getNoteVersionDetail(id, versionId) {
  return request.get(`/api/notes/${id}/versions/${versionId}`)
}

export function restoreNoteVersion(id, versionId) {
  return request.post(`/api/notes/${id}/versions/${versionId}/restore`)
}

export function deleteNoteVersion(id, versionId) {
  return request.post(`/api/notes/${id}/versions/${versionId}/delete`)
}

export function getBacklinks(id) {
  return request.get(`/api/notes/${id}/backlinks`)
}

export function getNoteGraph() {
  return request.get('/api/notes/graph')
}

export function getLinkedNotes(id) {
  return request.get(`/api/notes/${id}/links`)
}

export function searchNotes(keyword, pageNum = 1, pageSize = 30) {
  return request.get('/api/notes/search', {
    params: {
      keyword,
      pageNum,
      pageSize,
    },
  })
}

export function toggleNoteStar(id) {
  return request.put(`/api/notes/${id}/star`)
}

export function addNote(data) {
  return request.post('/api/notes', data)
}

export function updateNote(id, data) {
  return request.put(`/api/notes/${id}`, data)
}

export function uploadNoteAsset(file, noteId) {
  const formData = new FormData()
  formData.append('file', file)
  if (noteId) {
    formData.append('noteId', String(noteId))
  }
  return request.post('/api/notes/assets/upload', formData)
}

export function suggestNotes(keyword, pageSize = 8) {
  return request.get('/api/notes', {
    params: {
      keyword,
      pageNum: 1,
      pageSize,
    },
  })
}
