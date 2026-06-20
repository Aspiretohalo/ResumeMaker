import request from '@/utils/request'

export function getAdminTemplates(params) {
  return request({ url: '/template/list', method: 'get', params })
}
export function publishTemplate(id) {
  return request({ url: `/admin/template/${id}/publish`, method: 'put' })
}
export function unpublishTemplate(id) {
  return request({ url: `/admin/template/${id}/unpublish`, method: 'put' })
}
export function getAdminUsers(params) {
  return request({ url: '/admin/user/list', method: 'get', params })
}
export function disableUser(id) {
  return request({ url: `/admin/user/${id}/disable`, method: 'put' })
}
export function getAdminParseTasks(params) {
  return request({ url: '/admin/parse-task/list', method: 'get', params })
}
