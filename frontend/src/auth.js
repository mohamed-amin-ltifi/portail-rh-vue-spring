import { computed, reactive } from 'vue'

const STORAGE_KEY = 'portail.session'

function restore() {
  try {
    const s = JSON.parse(localStorage.getItem(STORAGE_KEY))
    if (s && new Date(s.expiresAt) > new Date()) return s
  } catch { /* corrupted storage */ }
  localStorage.removeItem(STORAGE_KEY)
  return null
}

const saved = restore()
export const session = reactive({
  token: saved?.token ?? null,
  expiresAt: saved?.expiresAt ?? null,
  user: saved?.user ?? null
})

export const isAuthenticated = computed(() => !!session.token && new Date(session.expiresAt) > new Date())
export const isAdmin = computed(() => session.user?.role === 'ADMIN')

export function setSession({ token, expiresAt, user }) {
  Object.assign(session, { token, expiresAt, user })
  localStorage.setItem(STORAGE_KEY, JSON.stringify({ token, expiresAt, user }))
}

export function clearSession() {
  Object.assign(session, { token: null, expiresAt: null, user: null })
  localStorage.removeItem(STORAGE_KEY)
}
