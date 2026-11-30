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

export const LEAVE_TYPES = {
  PAID_LEAVE: { label: 'Congés payés', icon: 'bi-sun' },
  RTT: { label: 'RTT', icon: 'bi-clock-history' },
  SICK: { label: 'Arrêt maladie', icon: 'bi-bandaid' },
  UNPAID: { label: 'Sans solde', icon: 'bi-wallet2' }
}

export const LEAVE_STATUSES = {
  PENDING: { label: 'En attente', badge: 'text-bg-warning' },
  APPROVED: { label: 'Validée', badge: 'text-bg-success' },
  REJECTED: { label: 'Refusée', badge: 'text-bg-danger' },
  CANCELLED: { label: 'Annulée', badge: 'text-bg-secondary' }
}

export const todayIso = () => {
  const d = new Date()
  return new Date(d.getTime() - d.getTimezoneOffset() * 60000).toISOString().slice(0, 10)
}

export const ANNOUNCEMENT_CATEGORIES = {
  INFO: { label: 'Information', icon: 'bi-info-circle', color: 'primary' },
  EVENT: { label: 'Événement', icon: 'bi-balloon', color: 'success' },
  HR: { label: 'RH', icon: 'bi-people', color: 'warning' },
  IT: { label: 'Informatique', icon: 'bi-pc-display', color: 'info' }
}

export const AUDIT_ACTIONS = {
  CREATE: { label: 'Création', badge: 'text-bg-success' },
  UPDATE: { label: 'Modification', badge: 'text-bg-primary' },
  DELETE: { label: 'Suppression', badge: 'text-bg-danger' },
  APPROVE: { label: 'Validation', badge: 'text-bg-success' },
  REJECT: { label: 'Refus', badge: 'text-bg-danger' },
  CANCEL: { label: 'Annulation', badge: 'text-bg-secondary' },
  LOGIN: { label: 'Connexion', badge: 'text-bg-light border' },
  LOGIN_FAILED: { label: 'Échec de connexion', badge: 'text-bg-warning' },
  PASSWORD_CHANGE: { label: 'Mot de passe', badge: 'text-bg-info' }
}

export const AUDIT_ENTITIES = {
  Employee: 'Employé',
  Department: 'Département',
  LeaveRequest: 'Congé',
  AppUser: 'Compte',
  Announcement: 'Annonce'
}

const dateTime = new Intl.DateTimeFormat('fr-FR', { dateStyle: 'short', timeStyle: 'short' })
export const formatDateTime = (v) => (v ? dateTime.format(new Date(v)) : '—')

const rtf = new Intl.RelativeTimeFormat('fr', { numeric: 'auto' })
export function timeAgo(v) {
  const seconds = (new Date(v) - Date.now()) / 1000
  const units = [['year', 31536000], ['month', 2592000], ['week', 604800], ['day', 86400], ['hour', 3600], ['minute', 60]]
  for (const [unit, s] of units) {
    if (Math.abs(seconds) >= s) return rtf.format(Math.round(seconds / s), unit)
  }
  return "à l'instant"
}
