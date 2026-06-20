import request from '@/utils/request'

export function getTemplateList(params) {
  return request({ url: '/template/list', method: 'get', params })
}
export function getTemplateDetail(id) {
  return request({ url: `/template/${id}`, method: 'get' })
}
export function createTemplate(data) {
  return request({ url: '/template', method: 'post', data })
}
export function updateTemplate(id, data) {
  return request({ url: `/template/${id}`, method: 'put', data })
}
export function deleteTemplate(id) {
  return request({ url: `/template/${id}`, method: 'delete' })
}
export function addTemplateModule(templateId, data) {
  return request({ url: `/template/${templateId}/module`, method: 'post', data })
}
export function updateTemplateModule(id, data) {
  return request({ url: `/template/module/${id}`, method: 'put', data })
}
export function deleteTemplateModule(id) {
  return request({ url: `/template/module/${id}`, method: 'delete' })
}
export function sortTemplateModules(templateId, moduleIds) {
  return request({ url: `/template/${templateId}/module/sort`, method: 'put', data: moduleIds })
}
