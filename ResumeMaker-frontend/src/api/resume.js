import request from '@/utils/request'

export function getResumeList(params) {
  return request({ url: '/resume/list', method: 'get', params })
}
export function getResumeDetail(id) {
  return request({ url: `/resume/${id}`, method: 'get' })
}
export function createResume(data) {
  return request({ url: '/resume', method: 'post', data })
}
export function updateResume(id, data) {
  return request({ url: `/resume/${id}`, method: 'put', data })
}
export function deleteResume(id) {
  return request({ url: `/resume/${id}`, method: 'delete' })
}
export function copyResume(id) {
  return request({ url: `/resume/${id}/copy`, method: 'post' })
}
export function resumeToTemplate(id) {
  return request({ url: `/resume/${id}/to-template`, method: 'post' })
}
export function saveResumeModules(id, data) {
  return request({ url: `/resume/${id}/modules`, method: 'put', data })
}
export function sortResumeModules(id, moduleIds) {
  return request({ url: `/resume/${id}/module/sort`, method: 'put', data: moduleIds })
}
export function addResumeModule(id, data) {
  return request({ url: `/resume/${id}/module/add`, method: 'post', data })
}
export function deleteResumeModule(id) {
  return request({ url: `/resume/module/${id}`, method: 'delete' })
}
export function exportPdf(data) {
  return request({ url: '/export/pdf', method: 'post', data, responseType: 'blob', timeout: 120000 })
}
export function exportDocx(id) {
  return request({ url: `/export/docx/${id}`, method: 'get', responseType: 'blob' })
}

export function uploadFile(file) {
  const fd = new FormData()
  fd.append('file', file)
  return request({ url: '/file/upload', method: 'post', data: fd })
}
