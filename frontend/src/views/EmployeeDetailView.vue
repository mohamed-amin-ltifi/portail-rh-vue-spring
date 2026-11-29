<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { employeesApi, departmentsApi, leavesApi, ApiError } from '../api/client'
import { session, isAdmin } from '../auth'
import { STATUSES, formatDate, formatSalary, initials, avatarColor } from '../format'
import { notify } from '../toast'
import { useLeaveActions } from '../composables'
import EmployeeForm from '../components/EmployeeForm.vue'
import LeaveForm from '../components/LeaveForm.vue'
import LeaveTable from '../components/LeaveTable.vue'
import LeaveBalanceCard from '../components/LeaveBalanceCard.vue'
import DecisionDialog from '../components/DecisionDialog.vue'

const props = defineProps({ id: { type: String, required: true } })
const employeeId = computed(() => Number(props.id))
const isSelf = computed(() => session.user?.employeeId === employeeId.value)
const canSeeLeaves = computed(() => isAdmin.value || isSelf.value)

const employee = ref(null)
const error = ref('')
const balance = ref(null)
const leaves = ref([])
const departments = ref([])
const account = ref(undefined) // undefined = loading, null = none
const editing = ref(false)
const showLeaveForm = ref(false)

const accountForm = reactive({ username: '', password: '', role: 'EMPLOYEE' })
const accountErrors = ref({})
const creatingAccount = ref(false)

const seniority = computed(() => {
  if (!employee.value?.hireDate) return ''
  const months = Math.floor((Date.now() - new Date(employee.value.hireDate)) / (1000 * 60 * 60 * 24 * 30.44))
  const y = Math.floor(months / 12)
  const m = months % 12
  return [y ? `${y} an${y > 1 ? 's' : ''}` : '', m ? `${m} mois` : ''].filter(Boolean).join(' ') || "moins d'un mois"
})

async function loadLeaves() {
  if (!canSeeLeaves.value) return
  const [b, l] = await Promise.all([
    leavesApi.balance({ employeeId: employeeId.value }),
    leavesApi.search({ employeeId: employeeId.value, size: 50 })
  ])
  balance.value = b
  leaves.value = l.content
}

const { decision, busy, decide, cancel } = useLeaveActions(loadLeaves)

async function loadAccount() {
  try {
    account.value = await employeesApi.account(employeeId.value)
  } catch (e) {
    if (e.status === 404) {
      account.value = null
      const emp = employee.value
      accountForm.username = `${emp.firstName}.${emp.lastName}`.normalize('NFD').replace(/\p{M}/gu, '').toLowerCase().replace(/[^a-z0-9._-]/g, '')
    } else throw e
  }
}

async function createAccount() {
  creatingAccount.value = true
  accountErrors.value = {}
  try {
    account.value = await employeesApi.createAccount(employeeId.value, accountForm)
    notify(`Compte « ${account.value.username} » créé`)
  } catch (e) {
    if (e instanceof ApiError && Object.keys(e.fieldErrors).length) accountErrors.value = e.fieldErrors
    else accountErrors.value = { username: e.message }
  } finally {
    creatingAccount.value = false
  }
}

function onSaved(saved) {
  employee.value = saved
  editing.value = false
  notify('Fiche mise à jour')
}

function onLeaveSaved() {
  showLeaveForm.value = false
  notify('Demande envoyée')
  loadLeaves()
}

onMounted(async () => {
  try {
    employee.value = await employeesApi.get(employeeId.value)
    await Promise.all([
      loadLeaves(),
      isAdmin.value ? loadAccount() : null,
      isAdmin.value ? departmentsApi.list().then((d) => (departments.value = d)) : null
    ])
  } catch (e) {
    error.value = e.status === 404 ? 'Cet employé n’existe pas ou a été supprimé.' : e.message
  }
})
</script>

<template>
  <nav aria-label="Fil d'Ariane" class="mb-3">
    <ol class="breadcrumb small mb-0">
      <li class="breadcrumb-item"><RouterLink to="/employes">Employés</RouterLink></li>
      <li class="breadcrumb-item active" aria-current="page">{{ employee ? `${employee.firstName} ${employee.lastName}` : '…' }}</li>
    </ol>
  </nav>

  <div v-if="error" class="alert alert-danger">{{ error }}</div>
  <div v-else-if="!employee" class="text-center py-5"><div class="spinner-border text-primary"></div></div>

  <template v-else>
    <div class="card mb-3">
      <div class="card-body d-flex flex-wrap align-items-center gap-3">
        <span class="avatar" style="width:64px;height:64px;font-size:1.4rem" :style="{ background: avatarColor(employee.id) }">{{ initials(employee) }}</span>
        <div class="flex-grow-1">
          <h1 class="h4 mb-1">{{ employee.firstName }} {{ employee.lastName }}
            <span class="badge align-middle fs-6 fw-normal ms-1" :class="STATUSES[employee.status].badge">{{ STATUSES[employee.status].label }}</span>
          </h1>
          <div class="text-secondary">{{ employee.jobTitle }} · {{ employee.departmentName ?? 'Sans département' }}</div>
        </div>
        <button v-if="isAdmin" class="btn btn-outline-primary" @click="editing = true"><i class="bi bi-pencil me-1"></i>Modifier</button>
      </div>
    </div>

    <div class="row g-3 mb-3">
      <div class="col-lg-6">
        <div class="card h-100">
          <div class="card-body">
            <h2 class="h6 mb-3">Informations</h2>
            <dl class="row mb-0 small">
              <dt class="col-sm-4 text-secondary fw-normal">Email</dt>
              <dd class="col-sm-8"><a :href="`mailto:${employee.email}`">{{ employee.email }}</a></dd>
              <dt class="col-sm-4 text-secondary fw-normal">Téléphone</dt>
              <dd class="col-sm-8">{{ employee.phone || '—' }}</dd>
              <dt class="col-sm-4 text-secondary fw-normal">Embauche</dt>
              <dd class="col-sm-8">{{ formatDate(employee.hireDate) }} <span class="text-secondary">({{ seniority }})</span></dd>
              <template v-if="isAdmin">
                <dt class="col-sm-4 text-secondary fw-normal">Salaire annuel</dt>
                <dd class="col-sm-8 mb-0">{{ formatSalary(employee.salary) }}</dd>
              </template>
            </dl>
          </div>
        </div>
      </div>
      <div v-if="balance" class="col-lg-6"><LeaveBalanceCard :balance="balance" /></div>
    </div>

    <div v-if="isAdmin" class="card mb-3">
      <div class="card-body">
        <h2 class="h6 mb-3"><i class="bi bi-person-lock me-1"></i>Compte d'accès au portail</h2>
        <div v-if="account === undefined" class="spinner-border spinner-border-sm text-primary"></div>
        <div v-else-if="account" class="small">
          Identifiant <strong>{{ account.username }}</strong> ·
          <span class="badge" :class="account.role === 'ADMIN' ? 'text-bg-primary' : 'text-bg-light border'">
            {{ account.role === 'ADMIN' ? 'Administrateur RH' : 'Employé' }}
          </span>
        </div>
        <form v-else class="row g-2 align-items-start" novalidate @submit.prevent="createAccount">
          <p class="small text-secondary mb-1">Cet employé n'a pas encore de compte. Créez-en un pour qu'il puisse poser ses congés.</p>
          <div class="col-md-4">
            <input v-model="accountForm.username" class="form-control form-control-sm" placeholder="Identifiant" aria-label="Identifiant"
                   :class="{ 'is-invalid': accountErrors.username }">
            <div class="invalid-feedback">{{ accountErrors.username }}</div>
          </div>
          <div class="col-md-3">
            <input v-model="accountForm.password" type="password" autocomplete="new-password" class="form-control form-control-sm"
                   placeholder="Mot de passe initial" aria-label="Mot de passe initial" :class="{ 'is-invalid': accountErrors.password }">
            <div class="invalid-feedback">{{ accountErrors.password }}</div>
          </div>
          <div class="col-md-3">
            <select v-model="accountForm.role" class="form-select form-select-sm" aria-label="Rôle">
              <option value="EMPLOYEE">Employé</option>
              <option value="ADMIN">Administrateur RH</option>
            </select>
          </div>
          <div class="col-md-2 d-grid">
            <button class="btn btn-sm btn-primary" :disabled="creatingAccount">Créer le compte</button>
          </div>
        </form>
      </div>
    </div>

    <div v-if="canSeeLeaves" class="card">
      <div class="card-header bg-white d-flex justify-content-between align-items-center py-3">
        <h2 class="h6 mb-0">Historique des congés</h2>
        <button v-if="isSelf || isAdmin" class="btn btn-sm btn-primary" @click="showLeaveForm = true">
          <i class="bi bi-calendar-plus me-1"></i>Nouvelle demande
        </button>
      </div>
      <LeaveTable :leaves="leaves"
                  @approve="(l) => (decision = { leave: l, approve: true })"
                  @reject="(l) => (decision = { leave: l, approve: false })"
                  @cancel="cancel" />
    </div>

    <EmployeeForm v-if="editing" :employee="employee" :departments="departments" @close="editing = false" @saved="onSaved" />
    <LeaveForm v-if="showLeaveForm" :employee-id="employeeId" :balance="balance"
               @close="showLeaveForm = false" @saved="onLeaveSaved" />
    <DecisionDialog v-if="decision" :leave="decision.leave" :approve="decision.approve" :busy="busy"
                    @cancel="decision = null" @confirm="decide" />
  </template>
</template>
