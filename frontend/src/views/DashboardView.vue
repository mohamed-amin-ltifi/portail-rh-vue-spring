<script setup>
import { computed, onMounted, ref } from 'vue'
import { employeesApi, leavesApi, announcementsApi } from '../api/client'
import { session, isAdmin } from '../auth'
import { formatSalary, formatDate, LEAVE_TYPES } from '../format'
import LeaveBalanceCard from '../components/LeaveBalanceCard.vue'
import AnnouncementCard from '../components/AnnouncementCard.vue'

const stats = ref(null)
const pending = ref([])
const balance = ref(null)
const announcements = ref([])
const error = ref('')

onMounted(async () => {
  try {
    const [s, p, b, a] = await Promise.all([
      employeesApi.stats(),
      leavesApi.search({ status: 'PENDING', size: 5, sort: 'startDate,asc' }).catch(() => null),
      session.user?.employeeId ? leavesApi.balance() : null,
      announcementsApi.feed({ size: 3 }).catch(() => null)
    ])
    stats.value = s
    announcements.value = a?.content ?? []
    pending.value = p?.content ?? []
    balance.value = b
  } catch (e) {
    error.value = e.message || 'Impossible de charger les statistiques'
  }
})

const cards = computed(() => {
  const s = stats.value
  const list = [
    { label: 'Employés', value: s.totalEmployees, icon: 'bi-people', bg: 'bg-primary-subtle text-primary', to: '/employes' },
    { label: 'Absents aujourd\'hui', value: s.employeesOnLeaveToday, icon: 'bi-airplane', bg: 'bg-info-subtle text-info', to: '/calendrier' },
    { label: 'Départements', value: s.totalDepartments, icon: 'bi-diagram-3', bg: 'bg-success-subtle text-success', to: '/departements' }
  ]
  if (isAdmin.value) {
    list.push({ label: 'Demandes à traiter', value: s.pendingLeaveRequests, icon: 'bi-hourglass-split', bg: 'bg-warning-subtle text-warning', to: '/conges' })
    list.push({ label: 'Salaire moyen', value: formatSalary(s.averageSalary), icon: 'bi-cash-coin', bg: 'bg-secondary-subtle text-secondary' })
  }
  return list
})

const maxCount = computed(() => Math.max(1, ...(stats.value?.employeesByDepartment ?? []).map((d) => d.count)))
const pct = (n) => (stats.value?.totalEmployees ? Math.round((n / stats.value.totalEmployees) * 100) : 0)
const firstName = computed(() => session.user?.displayName?.split(' ')[0])
</script>

<template>
  <div class="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-4">
    <div>
      <h1 class="h3 mb-1">Bonjour {{ firstName }} 👋</h1>
      <p class="text-secondary mb-0">Vue d'ensemble des effectifs de l'entreprise</p>
    </div>
    <RouterLink to="/conges" class="btn btn-primary"><i class="bi bi-calendar-plus me-1"></i>{{ isAdmin ? 'Gérer les congés' : 'Poser un congé' }}</RouterLink>
  </div>

  <div v-if="error" class="alert alert-danger">{{ error }}</div>
  <div v-else-if="!stats" class="text-center py-5"><div class="spinner-border text-primary"></div></div>

  <template v-else>
    <div class="row g-3 mb-4 row-cols-1 row-cols-sm-2" :class="isAdmin ? 'row-cols-xl-5' : 'row-cols-lg-3'">
      <div v-for="card in cards" :key="card.label" class="col">
        <component :is="card.to ? 'RouterLink' : 'div'" :to="card.to" class="card stat-card h-100 text-decoration-none text-body">
          <div class="card-body d-flex align-items-center gap-3">
            <div class="icon" :class="card.bg"><i class="bi" :class="card.icon"></i></div>
            <div>
              <div class="text-secondary small">{{ card.label }}</div>
              <div class="fs-4 fw-semibold">{{ card.value }}</div>
            </div>
          </div>
        </component>
      </div>
    </div>

    <div v-if="announcements.length" class="mb-4">
      <div class="d-flex justify-content-between align-items-center mb-2">
        <h2 class="h6 mb-0"><i class="bi bi-megaphone me-1"></i>Dernières annonces</h2>
        <RouterLink to="/annonces" class="small">Toutes les annonces</RouterLink>
      </div>
      <div class="row g-3">
        <div v-for="a in announcements" :key="a.id" class="col-md-4">
          <RouterLink to="/annonces" class="text-decoration-none text-body d-block h-100">
            <AnnouncementCard :announcement="a" compact />
          </RouterLink>
        </div>
      </div>
    </div>

    <div class="row g-3 mb-3">
      <div v-if="balance" class="col-lg-5"><LeaveBalanceCard :balance="balance" /></div>
      <div v-if="isAdmin || balance" :class="balance ? 'col-lg-7' : 'col-12'">
        <div class="card h-100">
          <div class="card-body">
            <div class="d-flex justify-content-between align-items-center mb-3">
              <h2 class="h6 mb-0">{{ isAdmin ? 'Demandes en attente de validation' : 'Mes demandes en attente' }}</h2>
              <RouterLink to="/conges" class="small">Tout voir</RouterLink>
            </div>
            <p v-if="!pending.length" class="text-secondary small mb-0"><i class="bi bi-check2-circle me-1"></i>Aucune demande en attente.</p>
            <ul v-else class="list-group list-group-flush">
              <li v-for="l in pending" :key="l.id" class="list-group-item px-0 d-flex justify-content-between align-items-center">
                <span>
                  <span class="fw-semibold">{{ isAdmin ? l.employeeName : LEAVE_TYPES[l.type].label }}</span>
                  <span class="small text-secondary d-block">
                    <template v-if="isAdmin">{{ LEAVE_TYPES[l.type].label }} · </template>{{ formatDate(l.startDate) }} → {{ formatDate(l.endDate) }}
                  </span>
                </span>
                <span class="badge text-bg-light border">{{ l.workingDays }} j</span>
              </li>
            </ul>
          </div>
        </div>
      </div>
    </div>

    <div class="row g-3">
      <div class="col-lg-7">
        <div class="card h-100">
          <div class="card-body">
            <h2 class="h6 mb-3">Effectif par département</h2>
            <p v-if="!stats.employeesByDepartment.length" class="text-secondary">Aucun département.</p>
            <div v-for="d in stats.employeesByDepartment" :key="d.departmentId" class="mb-3">
              <div class="d-flex justify-content-between small mb-1">
                <RouterLink :to="{ path: '/employes', query: { departmentId: d.departmentId } }" class="text-body text-decoration-none">
                  {{ d.departmentName }}
                </RouterLink>
                <span class="fw-semibold">{{ d.count }}</span>
              </div>
              <div class="progress" style="height: 8px" role="progressbar" :aria-valuenow="d.count" :aria-label="d.departmentName">
                <div class="progress-bar" :style="{ width: (d.count / maxCount) * 100 + '%' }"></div>
              </div>
            </div>
          </div>
        </div>
      </div>
      <div class="col-lg-5">
        <div class="card h-100">
          <div class="card-body">
            <h2 class="h6 mb-3">Répartition par statut</h2>
            <ul class="list-group list-group-flush">
              <li class="list-group-item d-flex justify-content-between align-items-center px-0">
                <span><span class="badge text-bg-success me-2">&nbsp;</span>Actifs</span>
                <span>{{ stats.activeEmployees }} <span class="text-secondary small">({{ pct(stats.activeEmployees) }} %)</span></span>
              </li>
              <li class="list-group-item d-flex justify-content-between align-items-center px-0">
                <span><span class="badge text-bg-warning me-2">&nbsp;</span>En congé</span>
                <span>{{ stats.onLeaveEmployees }} <span class="text-secondary small">({{ pct(stats.onLeaveEmployees) }} %)</span></span>
              </li>
              <li class="list-group-item d-flex justify-content-between align-items-center px-0">
                <span><span class="badge text-bg-secondary me-2">&nbsp;</span>Inactifs</span>
                <span>{{ stats.inactiveEmployees }} <span class="text-secondary small">({{ pct(stats.inactiveEmployees) }} %)</span></span>
              </li>
            </ul>
          </div>
        </div>
      </div>
    </div>
  </template>
</template>
