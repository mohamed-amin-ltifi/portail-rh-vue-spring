<script setup>
import { onMounted, reactive, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { employeesApi, departmentsApi } from '../api/client'
import { STATUSES, formatSalary, formatDate, initials, avatarColor } from '../format'
import { notify } from '../toast'
import { isAdmin } from '../auth'
import EmployeeForm from '../components/EmployeeForm.vue'
import ConfirmDialog from '../components/ConfirmDialog.vue'

const route = useRoute()
const departments = ref([])
const page = ref(null)
const loading = ref(false)
const error = ref('')

const filters = reactive({
  q: '',
  departmentId: route.query.departmentId ? Number(route.query.departmentId) : null,
  status: null
})
const paging = reactive({ page: 0, size: 10, sortField: 'lastName', sortDir: 'asc' })

const editing = ref(undefined) // undefined = closed, null = new, object = edit
const toDelete = ref(null)
const deleting = ref(false)

async function load() {
  loading.value = true
  error.value = ''
  try {
    page.value = await employeesApi.search({
      ...filters,
      page: paging.page,
      size: paging.size,
      sort: `${paging.sortField},${paging.sortDir}`
    })
  } catch (e) {
    error.value = e.message || 'Impossible de charger les employés'
  } finally {
    loading.value = false
  }
}

let debounce
watch(() => filters.q, () => {
  clearTimeout(debounce)
  debounce = setTimeout(() => { paging.page = 0; load() }, 300)
})
watch(() => [filters.departmentId, filters.status, paging.size], () => { paging.page = 0; load() })

function sortBy(field) {
  if (paging.sortField === field) paging.sortDir = paging.sortDir === 'asc' ? 'desc' : 'asc'
  else { paging.sortField = field; paging.sortDir = 'asc' }
  load()
}
const sortIcon = (field) => paging.sortField !== field ? 'bi-arrow-down-up text-body-tertiary'
  : paging.sortDir === 'asc' ? 'bi-sort-up' : 'bi-sort-down'

function goTo(p) { paging.page = p; load() }

const exporting = ref(false)
async function exportCsv() {
  exporting.value = true
  try {
    await employeesApi.exportCsv({ ...filters, sort: undefined })
  } catch (e) {
    notify(e.message, 'danger')
  } finally {
    exporting.value = false
  }
}

function resetFilters() {
  filters.q = ''
  filters.departmentId = null
  filters.status = null
}

function onSaved(saved) {
  notify(editing.value ? `${saved.firstName} ${saved.lastName} a été mis à jour` : `${saved.firstName} ${saved.lastName} a été ajouté`)
  editing.value = undefined
  load()
}

async function confirmDelete() {
  deleting.value = true
  try {
    await employeesApi.remove(toDelete.value.id)
    notify(`${toDelete.value.firstName} ${toDelete.value.lastName} a été supprimé`)
    toDelete.value = null
    if (page.value.content.length === 1 && paging.page > 0) paging.page--
    load()
  } catch (e) {
    notify(e.message, 'danger')
  } finally {
    deleting.value = false
  }
}

onMounted(async () => {
  load()
  try { departments.value = await departmentsApi.list() } catch { /* shown via list error */ }
})
</script>

<template>
  <div class="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-4">
    <div>
      <h1 class="h3 mb-1">Employés</h1>
      <p class="text-secondary mb-0">{{ page ? page.totalElements : '…' }} employé(s) trouvé(s)</p>
    </div>
    <div v-if="isAdmin" class="d-flex gap-2">
      <button class="btn btn-outline-secondary" :disabled="exporting" @click="exportCsv">
        <span v-if="exporting" class="spinner-border spinner-border-sm me-1"></span><i v-else class="bi bi-download me-1"></i>Exporter CSV
      </button>
      <button class="btn btn-primary" @click="editing = null"><i class="bi bi-person-plus me-1"></i>Nouvel employé</button>
    </div>
  </div>

  <div class="card mb-3">
    <div class="card-body row g-2 align-items-center">
      <div class="col-md-5">
        <div class="input-group">
          <span class="input-group-text bg-white"><i class="bi bi-search"></i></span>
          <input v-model="filters.q" class="form-control" placeholder="Rechercher par nom, email, poste…" aria-label="Rechercher">
        </div>
      </div>
      <div class="col-md-3">
        <select v-model="filters.departmentId" class="form-select" aria-label="Département">
          <option :value="null">Tous les départements</option>
          <option v-for="d in departments" :key="d.id" :value="d.id">{{ d.name }}</option>
        </select>
      </div>
      <div class="col-md-2">
        <select v-model="filters.status" class="form-select" aria-label="Statut">
          <option :value="null">Tous statuts</option>
          <option v-for="(s, key) in STATUSES" :key="key" :value="key">{{ s.label }}</option>
        </select>
      </div>
      <div class="col-md-2 text-md-end">
        <button class="btn btn-link text-decoration-none" @click="resetFilters"><i class="bi bi-x-circle me-1"></i>Réinitialiser</button>
      </div>
    </div>
  </div>

  <div v-if="error" class="alert alert-danger">{{ error }}</div>

  <div class="card">
    <div class="table-responsive">
      <table class="table table-hover align-middle mb-0">
        <thead class="table-light">
          <tr>
            <th class="sortable ps-3" @click="sortBy('lastName')">Employé <i class="bi" :class="sortIcon('lastName')"></i></th>
            <th class="sortable" @click="sortBy('jobTitle')">Poste <i class="bi" :class="sortIcon('jobTitle')"></i></th>
            <th>Département</th>
            <th class="sortable" @click="sortBy('hireDate')">Embauche <i class="bi" :class="sortIcon('hireDate')"></i></th>
            <th v-if="isAdmin" class="sortable text-end" @click="sortBy('salary')">Salaire <i class="bi" :class="sortIcon('salary')"></i></th>
            <th>Statut</th>
            <th class="text-end pe-3">Actions</th>
          </tr>
        </thead>
        <tbody :class="{ 'opacity-50': loading }">
          <tr v-if="page && !page.content.length">
            <td :colspan="isAdmin ? 7 : 6" class="text-center text-secondary py-5">
              <i class="bi bi-inbox fs-2 d-block mb-2"></i>Aucun employé ne correspond à ces critères.
            </td>
          </tr>
          <tr v-for="emp in page?.content ?? []" :key="emp.id">
            <td class="ps-3">
              <div class="d-flex align-items-center gap-2">
                <span class="avatar" :style="{ background: avatarColor(emp.id) }">{{ initials(emp) }}</span>
                <div>
                  <RouterLink :to="`/employes/${emp.id}`" class="fw-semibold text-body text-decoration-none">
                    {{ emp.firstName }} {{ emp.lastName }}
                  </RouterLink>
                  <div class="small text-secondary">{{ emp.email }}</div>
                </div>
              </div>
            </td>
            <td>{{ emp.jobTitle }}</td>
            <td>{{ emp.departmentName ?? '—' }}</td>
            <td>{{ formatDate(emp.hireDate) }}</td>
            <td v-if="isAdmin" class="text-end">{{ formatSalary(emp.salary) }}</td>
            <td><span class="badge" :class="STATUSES[emp.status].badge">{{ STATUSES[emp.status].label }}</span></td>
            <td class="text-end pe-3 text-nowrap">
              <RouterLink :to="`/employes/${emp.id}`" class="btn btn-sm btn-outline-primary" :class="{ 'me-1': isAdmin }" title="Voir la fiche">
                <i class="bi bi-eye"></i><span class="visually-hidden">Voir la fiche</span>
              </RouterLink>
              <template v-if="isAdmin">
              <button class="btn btn-sm btn-outline-secondary me-1" title="Modifier" @click="editing = emp">
                <i class="bi bi-pencil"></i><span class="visually-hidden">Modifier</span>
              </button>
              <button class="btn btn-sm btn-outline-danger" title="Supprimer" @click="toDelete = emp">
                <i class="bi bi-trash"></i><span class="visually-hidden">Supprimer</span>
              </button>
              </template>
            </td>
          </tr>
        </tbody>
      </table>
    </div>

    <div v-if="page && page.totalPages > 0" class="card-footer bg-white d-flex flex-wrap justify-content-between align-items-center gap-2">
      <div class="d-flex align-items-center gap-2 small text-secondary">
        Afficher
        <select v-model.number="paging.size" class="form-select form-select-sm w-auto" aria-label="Taille de page">
          <option :value="5">5</option><option :value="10">10</option><option :value="25">25</option>
        </select>
        par page
      </div>
      <nav aria-label="Pagination">
        <ul class="pagination pagination-sm mb-0">
          <li class="page-item" :class="{ disabled: page.page === 0 }">
            <button class="page-link" @click="goTo(page.page - 1)">Précédent</button>
          </li>
          <li v-for="p in page.totalPages" :key="p" class="page-item" :class="{ active: p - 1 === page.page }">
            <button class="page-link" @click="goTo(p - 1)">{{ p }}</button>
          </li>
          <li class="page-item" :class="{ disabled: page.page >= page.totalPages - 1 }">
            <button class="page-link" @click="goTo(page.page + 1)">Suivant</button>
          </li>
        </ul>
      </nav>
    </div>
  </div>

  <EmployeeForm v-if="editing !== undefined" :employee="editing" :departments="departments"
                @close="editing = undefined" @saved="onSaved" />
  <ConfirmDialog v-if="toDelete" title="Supprimer l'employé" :busy="deleting"
                 :message="`Voulez-vous vraiment supprimer ${toDelete.firstName} ${toDelete.lastName} ? Cette action est irréversible.`"
                 @cancel="toDelete = null" @confirm="confirmDelete" />
</template>
