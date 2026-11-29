// Thin wrapper around fetch for the Spring Boot REST API.
export class ApiError extends Error {
  constructor(status, problem) {
    super(problem?.detail || `Erreur HTTP ${status}`)
    this.status = status
    this.fieldErrors = problem?.errors || {}
  }
}

async function request(method, url, body) {
  const res = await fetch(url, {
    method,
    headers: body ? { 'Content-Type': 'application/json' } : {},
    body: body ? JSON.stringify(body) : undefined
  })
  if (!res.ok) {
    let problem = null
    try { problem = await res.json() } catch { /* empty body */ }
    throw new ApiError(res.status, problem)
  }
  return res.status === 204 ? null : res.json()
}

function query(params) {
  const qs = new URLSearchParams()
  Object.entries(params).forEach(([k, v]) => {
    if (v !== null && v !== undefined && v !== '') qs.append(k, v)
  })
  return qs.toString()
}

export const employeesApi = {
  search: (params) => request('GET', `/api/employees?${query(params)}`),
  stats: () => request('GET', '/api/employees/stats'),
  create: (data) => request('POST', '/api/employees', data),
  update: (id, data) => request('PUT', `/api/employees/${id}`, data),
  remove: (id) => request('DELETE', `/api/employees/${id}`)
}

export const departmentsApi = {
  list: () => request('GET', '/api/departments'),
  create: (data) => request('POST', '/api/departments', data),
  update: (id, data) => request('PUT', `/api/departments/${id}`, data),
  remove: (id) => request('DELETE', `/api/departments/${id}`)
}
