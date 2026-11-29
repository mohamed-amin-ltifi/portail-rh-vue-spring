<script setup>
import { onMounted, reactive, ref, watch } from 'vue'
import { leavesApi, employeesApi } from '../api/client'
import { session, isAdmin } from '../auth'
import { LEAVE_STATUSES } from '../format'
import { notify } from '../toast'
import { useLeaveActions } from '../composables'
import LeaveForm from '../components/LeaveForm.vue'
import LeaveTable from '../components/LeaveTable.vue'
import LeaveBalanceCard from '../components/LeaveBalanceCard.vue'
import DecisionDialog from '../components/DecisionDialog.vue'

const page = ref(null)
const balance = ref(null)
const employees = ref([])
const loading = ref(false)
const error = ref('')
const showForm = ref(false)
const filters = reactive({ status: isAdmin.value ? 'PENDING' : null, employeeId: null, page: 0 })

async function load() {
  loading.value = true
  error.value = ''
  try {
    page.value = await leavesApi.search({ ...filters, size: 10 })
    if (session.user?.employeeId) balance.value = await leavesApi.balance()
  } catch (e) {
    error.value = e.message
  } finally {
    loading.value = false
  }
}

const { decision, busy, decide, cancel } = useLeaveActions(load)

watch(() => [filters.status, filters.employeeId], () => { filters.page = 0; load() })

function onSaved() {
  showForm.value = false
  notify('Demande envoyée')
  if (isAdmin.value) filters.status = 'PENDING'
  load()
}

onMounted(async () => {
  load()
  if (isAdmin.value) {
    employees.value = (await employeesApi.search({ size: 100, sort: 'lastName,asc' })).content
  }
})
</script>

<template>
  <div class="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-4">
    <div>
      <h1 class="h3 mb-1">Congés</h1>
      <p class="text-secondary mb-0">{{ isAdmin ? 'Suivi et validation des demandes' : 'Mes demandes de congé' }}</p>
    </div>
    <button v-if="session.user?.employeeId || isAdmin" class="btn btn-primary" @click="showForm = true">
      <i class="bi bi-calendar-plus me-1"></i>Nouvelle demande
    </button>
  </div>

  <div v-if="balance" class="row g-3 mb-3">
    <div class="col-md-6 col-lg-5"><LeaveBalanceCard :balance="balance" /></div>
  </div>

  <div class="card mb-3">
    <div class="card-body d-flex flex-wrap gap-2 align-items-center">
      <div class="btn-group" role="group" aria-label="Filtrer par statut">
        <button class="btn btn-sm" :class="filters.status === null ? 'btn-primary' : 'btn-outline-secondary'" @click="filters.status = null">Toutes</button>
        <button v-for="(s, key) in LEAVE_STATUSES" :key="key" class="btn btn-sm"
                :class="filters.status === key ? 'btn-primary' : 'btn-outline-secondary'" @click="filters.status = key">
          {{ s.label }}
        </button>
      </div>
      <select v-if="isAdmin" v-model="filters.employeeId" class="form-select form-select-sm w-auto ms-md-auto" aria-label="Employé">
        <option :value="null">Tous les employés</option>
        <option v-for="e in employees" :key="e.id" :value="e.id">{{ e.lastName }} {{ e.firstName }}</option>
      </select>
    </div>
  </div>

  <div v-if="error" class="alert alert-danger">{{ error }}</div>

  <div class="card">
    <LeaveTable :leaves="page?.content ?? []" :show-employee="isAdmin" :loading="loading"
                @approve="(l) => (decision = { leave: l, approve: true })"
                @reject="(l) => (decision = { leave: l, approve: false })"
                @cancel="cancel" />
    <div v-if="page && page.totalPages > 1" class="card-footer bg-white d-flex justify-content-between align-items-center">
      <span class="small text-secondary">Page {{ page.page + 1 }} / {{ page.totalPages }} · {{ page.totalElements }} demande(s)</span>
      <div class="btn-group">
        <button class="btn btn-sm btn-outline-secondary" :disabled="page.page === 0" @click="filters.page--; load()">Précédent</button>
        <button class="btn btn-sm btn-outline-secondary" :disabled="page.page >= page.totalPages - 1" @click="filters.page++; load()">Suivant</button>
      </div>
    </div>
  </div>

  <LeaveForm v-if="showForm" :employees="isAdmin ? employees : null"
             :employee-id="isAdmin ? null : session.user?.employeeId" :balance="balance"
             @close="showForm = false" @saved="onSaved" />
  <DecisionDialog v-if="decision" :leave="decision.leave" :approve="decision.approve" :busy="busy"
                  @cancel="decision = null" @confirm="decide" />
</template>
