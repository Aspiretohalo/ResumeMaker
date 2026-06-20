import request from '@/utils/request'

export function uploadResume(file) {
  const formData = new FormData()
  formData.append('file', file)
  return request({ url: '/parse/upload', method: 'post', data: formData, headers: { 'Content-Type': 'multipart/form-data' }, timeout: 60000 })
}
export function getParseResult(taskId) {
  return request({ url: `/parse/${taskId}`, method: 'get' })
}
export function importParseResult(taskId, templateId) {
  return request({ url: `/parse/${taskId}/import`, method: 'post', params: { templateId } })
}
