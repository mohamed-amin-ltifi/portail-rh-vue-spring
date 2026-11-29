<script setup>
import { computed, reactive, ref } from 'vue'
import { leavesApi, ApiError } from '../api/client'
import { LEAVE_TYPES, todayIso } from '../format'

const props = defineProps({
  /** When provided (admin), the request can be filed for any of these employees. */
  employees: { type: Array, default: null },
  employeeId: { type: Number, default: null },
  balance: { type: Object, default: null }
})
const emit = defineEmits(['saved', 'close'])

const form = reactive({
  employeeId: props.employeeId,
  type: 'PAID_LEAVE',
  startDate: todayIso(),
  endDate: todayIso(),
  reason: ''
})
const errors = ref({})
const generalError = ref('')
const saving = ref(false)

/** Weekday count shown as a preview; the server also removes public holidays. */
const estimate = computed(() => {
  if (!form.startDate || !form.endDate || form.endDate < form.startDate) return 0
  let n = 0
  for (let d = new Date(form.startDate + 'T00:00:00'); d <= new Date(form.endDate + 'T00:00:00'); d.setDate(d.getDate() + 1)) {
    if (d.getDay() !== 0 && d.getDay() !== 6) n++
  }
  return n
})

function onStartChange() {
  if (form.endDate < form.startDate) form.endDate = form.startDate
}

async function submit() {
  saving.value = true
  errors.value = {}
  generalError.value = ''
  try {
    const saved = await leavesApi.create({ ...form, reason: form.reason || null })
    emit('saved', saved)
  } catch (e) {
    if (e instanceof ApiError && Object.keys(e.fieldErrors).length) errors.value = e.fieldErrors
    else generalError.value = e.message
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <div class="modal d-block" tabindex="-1" style="background: rgba(0,0,0,.4)" @click.self="emit('close')">
    <div class="modal-dialog modal-dialog-centered">
      <form class="modal-content" novalidate @submit.prevent="submit">
        <div class="modal-header">
          <h5 class="modal-title">Nouvelle demande de congé</h5>
          <button type="button" class="btn-close" aria-label="Fermer" @click="emit('close')"></button>
        </div>
        <div class="modal-body">
          <div v-if="generalError" class="alert alert-danger py-2">{{ generalError }}</div>
          <div class="row g-3">
            <div v-if="employees" class="col-12">
              <label class="form-label" for="leaveEmployee">Employé</label>
              <select id="leaveEmployee" v-model="form.employeeId" class="form-select" required>
                <option :value="null" disabled>Choisir un employé…</option>
                <option v-for="e in employees" :key="e.id" :value="e.id">{{ e.lastName }} {{ e.firstName }}</option>
              </select>
            </div>
            <div class="col-12">
              <label class="form-label" for="leaveType">Type</label>
              <select id="leaveType" v-model="form.type" class="form-select" :class="{ 'is-invalid': errors.type }">
                <option v-for="(t, key) in LEAVE_TYPES" :key="key" :value="key">{{ t.label }}</option>
              </select>
              <div class="invalid-feedback">{{ errors.type }}</div>
            </div>
            <div class="col-6">
              <label class="form-label" for="leaveStart">Du</label>
              <input id="leaveStart" v-model="form.startDate" type="date" class="form-control"
                     :class="{ 'is-invalid': errors.startDate }" @change="onStartChange">
              <div class="invalid-feedback">{{ errors.startDate }}</div>
            </div>
            <div class="col-6">
              <label class="form-label" for="leaveEnd">Au (inclus)</label>
              <input id="leaveEnd" v-model="form.endDate" type="date" :min="form.startDate" class="form-control"
                     :class="{ 'is-invalid': errors.endDate }">
              <div class="invalid-feedback">{{ errors.endDate }}</div>
            </div>
            <div class="col-12">
              <div class="bg-light rounded p-2 small d-flex justify-content-between">
                <span><i class="bi bi-calendar-week me-1"></i>Environ <strong>{{ estimate }}</strong> jour(s) ouvré(s)</span>
                <span v-if="balance && form.type === 'PAID_LEAVE'" class="text-secondary">Solde disponible : {{ balance.remaining }} j</span>
              </div>
              <div class="form-text">Les jours fériés sont déduits automatiquement.</div>
            </div>
            <div class="col-12">
              <label class="form-label" for="leaveReason">Motif <span class="text-secondary">(facultatif)</span></label>
              <textarea id="leaveReason" v-model="form.reason" rows="2" maxlength="500" class="form-control"
                        :class="{ 'is-invalid': errors.reason }"></textarea>
              <div class="invalid-feedback">{{ errors.reason }}</div>
            </div>
          </div>
        </div>
        <div class="modal-footer">
          <button type="button" class="btn btn-light" @click="emit('close')">Annuler</button>
          <button class="btn btn-primary" :disabled="saving || (employees && !form.employeeId)">
            <span v-if="saving" class="spinner-border spinner-border-sm me-1"></span>Envoyer la demande
          </button>
        </div>
      </form>
    </div>
  </div>
</template>
