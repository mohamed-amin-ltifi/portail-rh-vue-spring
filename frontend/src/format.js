export const STATUSES = {
  ACTIVE: { label: 'Actif', badge: 'text-bg-success' },
  ON_LEAVE: { label: 'En congé', badge: 'text-bg-warning' },
  INACTIVE: { label: 'Inactif', badge: 'text-bg-secondary' }
}

const currency = new Intl.NumberFormat('fr-FR', { style: 'currency', currency: 'EUR', maximumFractionDigits: 0 })
const date = new Intl.DateTimeFormat('fr-FR', { dateStyle: 'medium' })

export const formatSalary = (v) => (v === null || v === undefined ? '—' : currency.format(v))
export const formatDate = (v) => (v ? date.format(new Date(v + 'T00:00:00')) : '—')
export const initials = (e) => `${e.firstName?.[0] ?? ''}${e.lastName?.[0] ?? ''}`.toUpperCase()

const COLORS = ['#2f4fd8', '#0e9f6e', '#d97706', '#c026d3', '#0891b2', '#dc2626', '#4f46e5']
export const avatarColor = (id) => COLORS[(id ?? 0) % COLORS.length]
