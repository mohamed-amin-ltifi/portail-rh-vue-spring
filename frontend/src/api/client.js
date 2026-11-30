// Thin wrapper around fetch for the Spring Boot REST API (JWT bearer auth).
import { session, clearSession } from '../auth'

export class ApiError extends Error {
  constructor(status, problem) {
    super(problem?.detail || (status === 403 ? 'Accès refusé' : `Erreur HTTP ${status}`))
    this.status = status
    this.fieldErrors = problem?.errors || {}
  }
}

let onUnauthorized = () => {}
export function setUnauthorizedHandler(fn) { onUnauthorized = fn }

async function send(method, url, body, { raw = false } = {}) {
  const headers = {}
  if (body !== undefined) headers['Content-Type'] = 'application/json'
  if (session.token) headers.Authorization = `Bearer ${session.token}`

  const res = await fetch(url, { method, headers, body: body !== undefined ? JSON.stringify(body) : undefined })
  if (res.status === 401 && session.token && !url.endsWith('/auth/login')) {
    clearSession()
    onUnauthorized()
  }
  if (!res.ok) {
    let problem = null
    try { problem = await res.json() } catch { /* empty body */ }
    throw new ApiError(res.status, problem)
  }
  if (raw) return res
  return res.status === 204 ? null : res.json()
}

function query(params = {}) {
  const qs = new URLSearchParams()
  Object.entries(params).forEach(([k, v]) => {
    if (v !== null && v !== undefined && v !== '') qs.append(k, v)
  })
  const s = qs.toString()
  return s ? `?${s}` : ''
}

async function download(url, filename) {
  const res = await send('GET', url, undefined, { raw: true })
  const blobUrl = URL.createObjectURL(await res.blob())
  const a = Object.assign(document.createElement('a'), { href: blobUrl, download: filename })
  document.body.appendChild(a)
  a.click()
  a.remove()
  URL.revokeObjectURL(blobUrl)
}

export const authApi = {
  login: (username, password) => send('POST', '/api/auth/login', { username, password }),
  me: () => send('GET', '/api/auth/me'),
  changePassword: (currentPassword, newPassword) => send('PUT', '/api/auth/password', { currentPassword, newPassword })
}

export const employeesApi = {
  search: (params) => send('GET', `/api/employees${query(params)}`),
  get: (id) => send('GET', `/api/employees/${id}`),
  stats: () => send('GET', '/api/employees/stats'),
  create: (data) => send('POST', '/api/employees', data),
  update: (id, data) => send('PUT', `/api/employees/${id}`, data),
  remove: (id) => send('DELETE', `/api/employees/${id}`),
  exportCsv: (params) => download(`/api/employees/export${query(params)}`, 'employes.csv'),
  account: (id) => send('GET', `/api/employees/${id}/account`),
  createAccount: (id, data) => send('POST', `/api/employees/${id}/account`, data)
}

export const departmentsApi = {
  list: () => send('GET', '/api/departments'),
  create: (data) => send('POST', '/api/departments', data),
  update: (id, data) => send('PUT', `/api/departments/${id}`, data),
  remove: (id) => send('DELETE', `/api/departments/${id}`)
}

export const leavesApi = {
  search: (params) => send('GET', `/api/leaves${query(params)}`),
  balance: (params) => send('GET', `/api/leaves/balance${query(params)}`),
  create: (data) => send('POST', '/api/leaves', data),
  approve: (id, comment) => send('POST', `/api/leaves/${id}/approve`, { comment }),
  reject: (id, comment) => send('POST', `/api/leaves/${id}/reject`, { comment }),
  cancel: (id) => send('POST', `/api/leaves/${id}/cancel`),
  calendar: (params) => send('GET', `/api/leaves/calendar${query(params)}`),
  holidays: (year) => send('GET', `/api/leaves/holidays?year=${year}`)
}

export const announcementsApi = {
  feed: (params) => send('GET', `/api/announcements${query(params)}`),
  create: (data) => send('POST', '/api/announcements', data),
  update: (id, data) => send('PUT', `/api/announcements/${id}`, data),
  remove: (id) => send('DELETE', `/api/announcements/${id}`)
}

export const notificationsApi = {
  feed: () => send('GET', '/api/notifications'),
  markRead: (id) => send('POST', `/api/notifications/${id}/read`),
  markAllRead: () => send('POST', '/api/notifications/read-all')
}

export const auditApi = {
  search: (params) => send('GET', `/api/audit${query(params)}`)
}
