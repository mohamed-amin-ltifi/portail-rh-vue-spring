<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { leavesApi, departmentsApi } from '../api/client'
import { session, isAdmin } from '../auth'
import { LEAVE_TYPES, LEAVE_STATUSES, todayIso } from '../format'

const TYPE_COLORS = { PAID_LEAVE: '#2f4fd8', RTT: '#0e9f6e', SICK: '#dc2626', UNPAID: '#d97706' }
const HIDDEN_COLOR = '#64748b'

const today = todayIso()
const cursor = ref(new Date(today.slice(0, 7) + '-01T00:00:00'))
const departmentId = ref(null)
const departments = ref([])
const entries = ref([])
const holidays = ref({})
const loading = ref(false)
const error = ref('')

const iso = (d) => `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
const monthLabel = computed(() => new Intl.DateTimeFormat('fr-FR', { month: 'long', year: 'numeric' }).format(cursor.value))

const days = computed(() => {
  const y = cursor.value.getFullYear()
  const m = cursor.value.getMonth()
  const count = new Date(y, m + 1, 0).getDate()
  return Array.from({ length: count }, (_, i) => {
    const d = new Date(y, m, i + 1)
    const key = iso(d)
    return {
      key,
      day: i + 1,
      weekday: new Intl.DateTimeFormat('fr-FR', { weekday: 'narrow' }).format(d),
      weekend: d.getDay() === 0 || d.getDay() === 6,
      holiday: holidays.value[key] ?? null,
      today: key === today
    }
  })
})

/** One row per employee, with each day mapped to the absence covering it. */
const rows = computed(() => {
  const map = new Map()
  for (const e of entries.value) {
    if (!map.has(e.employeeId)) map.set(e.employeeId, { id: e.employeeId, name: e.employeeName, dept: e.departmentName, leaves: [] })
    map.get(e.employeeId).leaves.push(e)
  }
  return [...map.values()].map((r) => ({
    ...r,
    cells: days.value.map((d) => {
      const l = r.leaves.find((x) => x.startDate <= d.key && x.endDate >= d.key)
      return l ? { leave: l, start: l.startDate === d.key || d.day === 1, end: l.endDate === d.key || d.day === days.value.length } : null
    })
  }))
})

const absentToday = computed(() => entries.value.filter((e) => e.status === 'APPROVED' && e.startDate <= today && e.endDate >= today).length)
const monthHolidays = computed(() => days.value.filter((d) => d.holiday))

const color = (l) => (l.type ? TYPE_COLORS[l.type] : HIDDEN_COLOR)
const tooltip = (l) => `${l.employeeName} — ${l.type ? LEAVE_TYPES[l.type].label : 'Absent'} du ${l.startDate} au ${l.endDate}` +
  (l.status === 'PENDING' ? ' (en attente)' : '')

async function load() {
  loading.value = true
  error.value = ''
  const first = days.value[0].key
  const last = days.value[days.value.length - 1].key
  try {
    const year = cursor.value.getFullYear()
    const [list, hol] = await Promise.all([
      leavesApi.calendar({ from: first, to: last, departmentId: departmentId.value }),
      leavesApi.holidays(year)
    ])
    entries.value = list
    holidays.value = Object.fromEntries(hol.map((h) => [h.date, h.name]))
  } catch (e) {
    error.value = e.message
  } finally {
    loading.value = false
  }
}

function shift(months) {
  const d = new Date(cursor.value)
  d.setMonth(d.getMonth() + months)
  cursor.value = d
}
function goToday() { cursor.value = new Date(today.slice(0, 7) + '-01T00:00:00') }

watch([cursor, departmentId], load)
onMounted(async () => {
  load()
  departments.value = await departmentsApi.list().catch(() => [])
})
</script>

<template>
  <div class="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-4">
    <div>
      <h1 class="h3 mb-1">Calendrier des absences</h1>
      <p class="text-secondary mb-0">
        {{ absentToday }} personne(s) absente(s) aujourd'hui
        <template v-if="!isAdmin"> · seules les absences validées sont affichées</template>
      </p>
    </div>
    <RouterLink to="/conges" class="btn btn-primary"><i class="bi bi-calendar-plus me-1"></i>Poser un congé</RouterLink>
  </div>

  <div class="card mb-3">
    <div class="card-body d-flex flex-wrap align-items-center gap-2">
      <div class="btn-group">
        <button class="btn btn-outline-secondary" aria-label="Mois précédent" @click="shift(-1)"><i class="bi bi-chevron-left"></i></button>
        <button class="btn btn-outline-secondary" @click="goToday">Aujourd'hui</button>
        <button class="btn btn-outline-secondary" aria-label="Mois suivant" @click="shift(1)"><i class="bi bi-chevron-right"></i></button>
      </div>
      <h2 class="h5 mb-0 ms-2 text-capitalize">{{ monthLabel }}</h2>
      <span v-if="loading" class="spinner-border spinner-border-sm text-primary ms-2"></span>
      <select v-model="departmentId" class="form-select w-auto ms-md-auto" aria-label="Département">
        <option :value="null">Tous les départements</option>
        <option v-for="d in departments" :key="d.id" :value="d.id">{{ d.name }}</option>
      </select>
    </div>
  </div>

  <div v-if="error" class="alert alert-danger">{{ error }}</div>

  <div class="card">
    <div class="cal-wrap">
      <table class="cal">
        <thead>
          <tr>
            <th class="name">Employé</th>
            <th v-for="d in days" :key="d.key" :class="{ off: d.weekend, holiday: d.holiday, today: d.today }" :title="d.holiday ?? ''">
              <div class="small">{{ d.weekday }}</div>{{ d.day }}
            </th>
          </tr>
        </thead>
        <tbody>
          <tr v-if="!rows.length">
            <td class="name text-secondary">—</td>
            <td :colspan="days.length" class="text-secondary py-4">Aucune absence ce mois-ci.</td>
          </tr>
          <tr v-for="r in rows" :key="r.id">
            <td class="name">
              <RouterLink :to="`/employes/${r.id}`" class="fw-semibold text-body text-decoration-none" :class="{ 'text-primary': r.id === session.user?.employeeId }">
                {{ r.name }}
              </RouterLink>
              <div class="text-secondary" style="font-size: .72rem">{{ r.dept ?? '—' }}</div>
            </td>
            <td v-for="(c, i) in r.cells" :key="i" :class="{ off: days[i].weekend, holiday: days[i].holiday, today: days[i].today }">
              <span v-if="c" class="bar" :class="{ start: c.start, end: c.end, pending: c.leave.status === 'PENDING' }"
                    :style="{ background: color(c.leave) }" :title="tooltip(c.leave)"></span>
            </td>
          </tr>
        </tbody>
      </table>
    </div>
    <div class="card-footer bg-white small text-secondary d-flex flex-wrap gap-3">
      <span v-for="(t, key) in LEAVE_TYPES" :key="key"><span class="legend-swatch" :style="{ background: TYPE_COLORS[key] }"></span>{{ t.label }}</span>
      <span v-if="!isAdmin"><span class="legend-swatch" :style="{ background: HIDDEN_COLOR }"></span>Absent (motif privé)</span>
      <span v-if="isAdmin"><span class="legend-swatch pending-swatch" style="background: #2f4fd8; opacity: .5"></span>{{ LEAVE_STATUSES.PENDING.label }}</span>
      <span><span class="legend-swatch border" style="background: repeating-linear-gradient(45deg, #f4f6fb, #f4f6fb 3px, #e1e5f0 3px, #e1e5f0 6px)"></span>Week-end / férié</span>
    </div>
  </div>

  <div v-if="monthHolidays.length" class="small text-secondary mt-3">
    <i class="bi bi-flag me-1"></i>Jours fériés :
    <span v-for="(h, i) in monthHolidays" :key="h.key">{{ h.day }} – {{ h.holiday }}<template v-if="i < monthHolidays.length - 1"> · </template></span>
  </div>
</template>
