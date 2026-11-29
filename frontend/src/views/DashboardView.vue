<script setup>
import { computed, onMounted, ref } from 'vue'
import { employeesApi } from '../api/client'
import { formatSalary } from '../format'

const stats = ref(null)
const error = ref('')

onMounted(async () => {
  try {
    stats.value = await employeesApi.stats()
  } catch (e) {
    error.value = e.message || 'Impossible de charger les statistiques'
  }
})

const maxCount = computed(() => Math.max(1, ...(stats.value?.employeesByDepartment ?? []).map((d) => d.count)))
const pct = (n) => (stats.value?.totalEmployees ? Math.round((n / stats.value.totalEmployees) * 100) : 0)
</script>

<template>
  <div class="d-flex justify-content-between align-items-center mb-4">
    <div>
      <h1 class="h3 mb-1">Tableau de bord</h1>
      <p class="text-secondary mb-0">Vue d'ensemble des effectifs de l'entreprise</p>
    </div>
    <RouterLink to="/employes" class="btn btn-primary"><i class="bi bi-people me-1"></i>Gérer les employés</RouterLink>
  </div>

  <div v-if="error" class="alert alert-danger">{{ error }}</div>
  <div v-else-if="!stats" class="text-center py-5"><div class="spinner-border text-primary"></div></div>

  <template v-else>
    <div class="row g-3 mb-4">
      <div class="col-sm-6 col-lg-3" v-for="card in [
        { label: 'Employés', value: stats.totalEmployees, icon: 'bi-people', bg: 'bg-primary-subtle text-primary' },
        { label: 'Actifs', value: stats.activeEmployees, icon: 'bi-person-check', bg: 'bg-success-subtle text-success' },
        { label: 'Départements', value: stats.totalDepartments, icon: 'bi-diagram-3', bg: 'bg-info-subtle text-info' },
        { label: 'Salaire moyen', value: formatSalary(stats.averageSalary), icon: 'bi-cash-coin', bg: 'bg-warning-subtle text-warning' }
      ]" :key="card.label">
        <div class="card stat-card h-100">
          <div class="card-body d-flex align-items-center gap-3">
            <div class="icon" :class="card.bg"><i class="bi" :class="card.icon"></i></div>
            <div>
              <div class="text-secondary small">{{ card.label }}</div>
              <div class="fs-4 fw-semibold">{{ card.value }}</div>
            </div>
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
