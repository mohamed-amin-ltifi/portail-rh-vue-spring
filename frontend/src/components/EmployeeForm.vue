<script setup>
import { reactive, ref } from 'vue'
import { employeesApi, ApiError } from '../api/client'
import { STATUSES } from '../format'

const props = defineProps({
  employee: { type: Object, default: null },
  departments: { type: Array, required: true }
})
const emit = defineEmits(['saved', 'close'])

const today = new Date().toISOString().slice(0, 10)
const e = props.employee
const form = reactive({
  firstName: e?.firstName ?? '',
  lastName: e?.lastName ?? '',
  email: e?.email ?? '',
  phone: e?.phone ?? '',
  jobTitle: e?.jobTitle ?? '',
  salary: e?.salary ?? null,
  hireDate: e?.hireDate ?? today,
  status: e?.status ?? 'ACTIVE',
  departmentId: e?.departmentId ?? null
})
const errors = ref({})
const generalError = ref('')
const saving = ref(false)

async function submit() {
  saving.value = true
  errors.value = {}
  generalError.value = ''
  try {
    const payload = { ...form, salary: form.salary === '' ? null : form.salary }
    const saved = e ? await employeesApi.update(e.id, payload) : await employeesApi.create(payload)
    emit('saved', saved)
  } catch (err) {
    if (err instanceof ApiError) {
      errors.value = err.fieldErrors
      generalError.value = err.status === 400 ? '' : err.message
      if (err.status === 409) errors.value = { email: err.message }
    } else {
      generalError.value = 'Impossible de joindre le serveur'
    }
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <div class="modal d-block" tabindex="-1" style="background: rgba(0,0,0,.4)" @click.self="emit('close')">
    <div class="modal-dialog modal-lg modal-dialog-centered modal-dialog-scrollable">
      <form class="modal-content" novalidate @submit.prevent="submit">
        <div class="modal-header">
          <h5 class="modal-title">{{ employee ? 'Modifier un employé' : 'Nouvel employé' }}</h5>
          <button type="button" class="btn-close" aria-label="Fermer" @click="emit('close')"></button>
        </div>
        <div class="modal-body">
          <div v-if="generalError && !errors.email" class="alert alert-danger">{{ generalError }}</div>
          <div class="row g-3">
            <div class="col-md-6">
              <label class="form-label" for="firstName">Prénom *</label>
              <input id="firstName" v-model="form.firstName" class="form-control" :class="{ 'is-invalid': errors.firstName }" required>
              <div class="invalid-feedback">{{ errors.firstName }}</div>
            </div>
            <div class="col-md-6">
              <label class="form-label" for="lastName">Nom *</label>
              <input id="lastName" v-model="form.lastName" class="form-control" :class="{ 'is-invalid': errors.lastName }" required>
              <div class="invalid-feedback">{{ errors.lastName }}</div>
            </div>
            <div class="col-md-6">
              <label class="form-label" for="email">Email *</label>
              <input id="email" v-model="form.email" type="email" class="form-control" :class="{ 'is-invalid': errors.email }" required>
              <div class="invalid-feedback">{{ errors.email }}</div>
            </div>
            <div class="col-md-6">
              <label class="form-label" for="phone">Téléphone</label>
              <input id="phone" v-model="form.phone" class="form-control" :class="{ 'is-invalid': errors.phone }">
              <div class="invalid-feedback">{{ errors.phone }}</div>
            </div>
            <div class="col-md-6">
              <label class="form-label" for="jobTitle">Poste *</label>
              <input id="jobTitle" v-model="form.jobTitle" class="form-control" :class="{ 'is-invalid': errors.jobTitle }" required>
              <div class="invalid-feedback">{{ errors.jobTitle }}</div>
            </div>
            <div class="col-md-6">
              <label class="form-label" for="department">Département</label>
              <select id="department" v-model="form.departmentId" class="form-select" :class="{ 'is-invalid': errors.departmentId }">
                <option :value="null">— Aucun —</option>
                <option v-for="d in departments" :key="d.id" :value="d.id">{{ d.name }}</option>
              </select>
            </div>
            <div class="col-md-4">
              <label class="form-label" for="salary">Salaire annuel (€)</label>
              <input id="salary" v-model.number="form.salary" type="number" min="0" step="100" class="form-control" :class="{ 'is-invalid': errors.salary }">
              <div class="invalid-feedback">{{ errors.salary }}</div>
            </div>
            <div class="col-md-4">
              <label class="form-label" for="hireDate">Date d'embauche *</label>
              <input id="hireDate" v-model="form.hireDate" type="date" :max="today" class="form-control" :class="{ 'is-invalid': errors.hireDate }" required>
              <div class="invalid-feedback">{{ errors.hireDate }}</div>
            </div>
            <div class="col-md-4">
              <label class="form-label" for="status">Statut</label>
              <select id="status" v-model="form.status" class="form-select">
                <option v-for="(s, key) in STATUSES" :key="key" :value="key">{{ s.label }}</option>
              </select>
            </div>
          </div>
        </div>
        <div class="modal-footer">
          <button type="button" class="btn btn-light" @click="emit('close')">Annuler</button>
          <button type="submit" class="btn btn-primary" :disabled="saving">
            <span v-if="saving" class="spinner-border spinner-border-sm me-1"></span>Enregistrer
          </button>
        </div>
      </form>
    </div>
  </div>
</template>
