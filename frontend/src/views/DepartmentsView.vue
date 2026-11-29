<script setup>
import { onMounted, reactive, ref } from 'vue'
import { departmentsApi, ApiError } from '../api/client'
import { notify } from '../toast'
import { isAdmin } from '../auth'
import ConfirmDialog from '../components/ConfirmDialog.vue'

const departments = ref([])
const loading = ref(true)
const error = ref('')

const form = reactive({ id: null, name: '', description: '' })
const formErrors = ref({})
const saving = ref(false)
const toDelete = ref(null)
const deleting = ref(false)

async function load() {
  try {
    departments.value = await departmentsApi.list()
    error.value = ''
  } catch (e) {
    error.value = e.message || 'Impossible de charger les départements'
  } finally {
    loading.value = false
  }
}

function edit(d) {
  Object.assign(form, { id: d.id, name: d.name, description: d.description ?? '' })
  formErrors.value = {}
}
function resetForm() {
  Object.assign(form, { id: null, name: '', description: '' })
  formErrors.value = {}
}

async function save() {
  saving.value = true
  formErrors.value = {}
  try {
    const payload = { name: form.name, description: form.description || null }
    if (form.id) {
      await departmentsApi.update(form.id, payload)
      notify('Département mis à jour')
    } else {
      await departmentsApi.create(payload)
      notify('Département créé')
    }
    resetForm()
    load()
  } catch (e) {
    if (e instanceof ApiError && e.status === 409) formErrors.value = { name: e.message }
    else if (e instanceof ApiError) formErrors.value = e.fieldErrors
    else notify('Impossible de joindre le serveur', 'danger')
  } finally {
    saving.value = false
  }
}

async function confirmDelete() {
  deleting.value = true
  try {
    await departmentsApi.remove(toDelete.value.id)
    notify(`Département « ${toDelete.value.name} » supprimé`)
    if (form.id === toDelete.value.id) resetForm()
    load()
  } catch (e) {
    notify(e.message, 'danger')
  } finally {
    toDelete.value = null
    deleting.value = false
  }
}

onMounted(load)
</script>

<template>
  <div class="mb-4">
    <h1 class="h3 mb-1">Départements</h1>
    <p class="text-secondary mb-0">Organisation des équipes de l'entreprise</p>
  </div>

  <div class="row g-3">
    <div v-if="isAdmin" class="col-lg-4 order-lg-2">
      <div class="card">
        <form class="card-body" novalidate @submit.prevent="save">
          <h2 class="h6 mb-3">{{ form.id ? 'Modifier le département' : 'Nouveau département' }}</h2>
          <div class="mb-3">
            <label class="form-label" for="deptName">Nom *</label>
            <input id="deptName" v-model="form.name" class="form-control" :class="{ 'is-invalid': formErrors.name }" required>
            <div class="invalid-feedback">{{ formErrors.name }}</div>
          </div>
          <div class="mb-3">
            <label class="form-label" for="deptDesc">Description</label>
            <textarea id="deptDesc" v-model="form.description" rows="3" class="form-control" :class="{ 'is-invalid': formErrors.description }"></textarea>
            <div class="invalid-feedback">{{ formErrors.description }}</div>
          </div>
          <div class="d-flex gap-2">
            <button class="btn btn-primary" :disabled="saving">
              <span v-if="saving" class="spinner-border spinner-border-sm me-1"></span>{{ form.id ? 'Enregistrer' : 'Créer' }}
            </button>
            <button v-if="form.id" type="button" class="btn btn-light" @click="resetForm">Annuler</button>
          </div>
        </form>
      </div>
    </div>

    <div :class="isAdmin ? 'col-lg-8 order-lg-1' : 'col-12'">
      <div v-if="error" class="alert alert-danger">{{ error }}</div>
      <div v-else-if="loading" class="text-center py-5"><div class="spinner-border text-primary"></div></div>
      <div v-else-if="!departments.length" class="card card-body text-center text-secondary py-5">Aucun département pour l'instant.</div>
      <div v-else class="row g-3">
        <div v-for="d in departments" :key="d.id" :class="isAdmin ? 'col-md-6' : 'col-md-6 col-lg-4'">
          <div class="card h-100" :class="{ 'border border-primary': form.id === d.id }">
            <div class="card-body d-flex flex-column">
              <div class="d-flex justify-content-between align-items-start mb-2">
                <h3 class="h6 mb-0">{{ d.name }}</h3>
                <span class="badge bg-primary-subtle text-primary">{{ d.employeeCount }} employé(s)</span>
              </div>
              <p class="small text-secondary flex-grow-1">{{ d.description || 'Pas de description' }}</p>
              <div class="d-flex gap-2">
                <RouterLink :to="{ path: '/employes', query: { departmentId: d.id } }" class="btn btn-sm btn-outline-primary">
                  <i class="bi bi-people me-1"></i>Voir
                </RouterLink>
                <button v-if="isAdmin" class="btn btn-sm btn-outline-secondary" @click="edit(d)"><i class="bi bi-pencil me-1"></i>Modifier</button>
                <button v-if="isAdmin" class="btn btn-sm btn-outline-danger ms-auto" :disabled="d.employeeCount > 0"
                        :title="d.employeeCount > 0 ? 'Réaffectez d\'abord les employés' : 'Supprimer'" @click="toDelete = d">
                  <i class="bi bi-trash"></i><span class="visually-hidden">Supprimer</span>
                </button>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>

  <ConfirmDialog v-if="toDelete" title="Supprimer le département" :busy="deleting"
                 :message="`Supprimer le département « ${toDelete.name} » ?`"
                 @cancel="toDelete = null" @confirm="confirmDelete" />
</template>
