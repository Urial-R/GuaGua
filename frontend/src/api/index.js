import axios from 'axios'
import { ElMessage } from 'element-plus'
import router from '../router'

const request = axios.create({
  baseURL: '/api',
  timeout: 15000
})

request.interceptors.request.use(config => {
  const token = localStorage.getItem('token')
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

request.interceptors.response.use(
  res => res.data,
  err => {
    const status = err.response?.status
    if (status === 401) {
      localStorage.removeItem('token')
      localStorage.removeItem('role')
      router.push('/login')
    }
    ElMessage.error(err.response?.data?.message || '请求失败')
    return Promise.reject(err)
  }
)

export default request

export const authApi = {
  adminLogin: (username, password) => request.post('/auth/admin/login', null, { params: { username, password } }),
  studentLogin: (studentNo, password) => request.post('/auth/student/login', null, { params: { studentNo, password } }),
  studentRegister: (data) => request.post('/auth/student/register', null, { params: data })
}

export const zoneApi = {
  list: (floor) => request.get('/zones', { params: { floor } }),
  create: (data) => request.post('/zones', data),
  update: (id, data) => request.put(`/zones/${id}`, data),
  remove: (id) => request.delete(`/zones/${id}`),
  updateStatus: (id, status) => request.put(`/zones/${id}/status`, { status })
}

export const seatApi = {
  map: (params) => request.get('/seats/map', { params }),
  getById: (id) => request.get(`/seats/${id}`),
  byZone: (zoneId) => request.get(`/seats/zone/${zoneId}`),
  update: (id, data) => request.put(`/seats/${id}`, data),
  updateStatus: (id, status) => request.put(`/seats/${id}/status`, { status }),
  batchStatus: (ids, status) => request.post('/seats/batch-status', { ids, status }),
  qrcode: (id) => request.get(`/seats/qrcode/${id}`),
  timeline: (id, date) => request.get(`/seats/timeline/${id}`, { params: { date } })
}

export const reservationApi = {
  create: (data) => request.post('/reservations', null, { params: data }),
  checkin: (id) => request.put(`/reservations/${id}/checkin`),
  cancel: (id) => request.put(`/reservations/${id}/cancel`),
  extend: (id, extendMinutes, idempotencyKey) => request.put(`/reservations/${id}/extend`, null, { params: { extendMinutes, idempotencyKey } }),
  confirmMember: (memberId) => request.put(`/reservations/members/${memberId}/confirm`),
  my: () => request.get('/reservations/my'),
  all: (params) => request.get('/reservations/all', { params })
}

export const reportApi = {
  create: (data) => request.post('/reports', null, { params: data }),
  my: () => request.get('/reports/my'),
  pending: () => request.get('/reports/pending'),
  handle: (id, data) => request.put(`/reports/${id}/handle`, data)
}

export const violationApi = {
  my: () => request.get('/violations/my'),
  all: () => request.get('/violations/all'),
  stats: () => request.get('/violations/stats')
}

export const messageApi = {
  list: (type) => request.get('/messages', { params: { type } }),
  read: (id) => request.put(`/messages/${id}/read`),
  readAll: () => request.put('/messages/read-all'),
  unreadCount: () => request.get('/messages/unread-count')
}

export const favoriteApi = {
  add: (seatId) => request.post('/favorites', null, { params: { seatId } }),
  remove: (id) => request.delete(`/favorites/${id}`),
  my: () => request.get('/favorites/my')
}

export const exchangeApi = {
  create: (data) => request.post('/exchanges', null, { params: data }),
  pending: () => request.get('/exchanges/pending'),
  handle: (id, data) => request.put(`/exchanges/${id}/handle`, data)
}

export const studentApi = {
  profile: () => request.get('/student/profile'),
  credit: () => request.get('/student/credit')
}

export const announcementApi = {
  published: () => request.get('/announcements'),
  all: () => request.get('/announcements/all'),
  create: (data) => request.post('/announcements', data),
  update: (id, data) => request.put(`/announcements/${id}`, data),
  updateStatus: (id, data) => request.put(`/announcements/${id}/status`, data),
  remove: (id) => request.delete(`/announcements/${id}`)
}

export const feedbackApi = {
  submit: (data) => request.post('/feedback', data),
  my: () => request.get('/feedback/my'),
  all: () => request.get('/feedback/all'),
  reply: (id, reply) => request.put(`/feedback/${id}/reply`, { reply }),
  archive: (id) => request.put(`/feedback/${id}/archive`)
}

export const statsApi = {
  overview: () => request.get('/stats/overview'),
  hourlyOccupancy: () => request.get('/stats/hourly-occupancy'),
  dailyTrend: (days) => request.get('/stats/daily-trend', { params: { days } }),
  zoneRanking: () => request.get('/stats/zone-ranking')
}

export const adminApi = {
  studentList: () => request.get('/admin/students/list'),
  config: () => request.get('/admin/config'),
  updateConfig: (key, configValue) => request.put(`/admin/config/${key}`, { configValue }),
  logs: (page, size) => request.get('/admin/logs', { params: { page, size } }),
  admins: () => request.get('/admin/admins'),
  addAdmin: (data) => request.post('/admin/admins', data),
  deleteAdmin: (id) => request.delete(`/admin/admins/${id}`),
  batchImport: (formData) => request.post('/admin/student/batch-import', formData, { headers: { 'Content-Type': 'multipart/form-data' } }),
  importTemplate: () => request.get('/admin/student/import-template'),
  banStudent: (id) => request.post(`/admin/student/${id}/ban`),
  updateCredit: (id, creditScore) => request.put(`/admin/student/${id}/credit`, { creditScore })
}
