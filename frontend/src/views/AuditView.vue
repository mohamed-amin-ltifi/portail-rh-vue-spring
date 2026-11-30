<script setup>
import { onMounted, reactive, ref, watch } from 'vue'
import { auditApi } from '../api/client'
import { AUDIT_ACTIONS, AUDIT_ENTITIES, formatDateTime } from '../format'

const page = ref(null)
const loading = ref(false)
const error = ref('')
const filters = reactive({ actor: '', entityType: null, action: null })
const pageIndex = ref(0)

async function load() {
  loading.value = true
  try {
    page.value = await auditApi.search({ ...filters, page: pageIndex.value, size: 20 })
    error.value = ''
  } catch (e) {
    error.value = e.message
  } finally {
    loading.value = false
  }
}

let debounce
watch(() => filters.actor, () => { clearTimeout(debounce); debounce = setTimeout(() => { pageIndex.value = 0; load() }, 300) })
watch(() => [filters.entityType, filters.action], () => { pageIndex.value = 0; load() })

onMounted(load)
</script>

<template>
  <div class="mb-4">
    <h1 class="h3 mb-1">Journal d'audit</h1>
    <p class="text-secondary mb-0">Historique des actions sensibles effectuées sur le portail</p>
  </div>

  <div class="card mb-3">
    <div class="card-body row g-2">
      <div class="col-md-4">
        <div class="input-group">
          <span class="input-group-text bg-white"><i class="bi bi-person"></i></span>
          <input v-model="filters.actor" class="form-control" placeholder="Utilisateur (identifiant exact)" aria-label="Utilisateur">
        </div>
      </div>
      <div class="col-md-4">
        <select v-model="filters.entityType" class="form-select" aria-label="Objet">
          <option :value="null">Tous les objets</option>
          <option v-for="(label, key) in AUDIT_ENTITIES" :key="key" :value="key">{{ label }}</option>
        </select>
      </div>
      <div class="col-md-4">
        <select v-model="filters.action" class="form-select" aria-label="Action">
          <option :value="null">Toutes les actions</option>
          <option v-for="(a, key) in AUDIT_ACTIONS" :key="key" :value="key">{{ a.label }}</option>
        </select>
      </div>
    </div>
  </div>

  <div v-if="error" class="alert alert-danger">{{ error }}</div>

  <div class="card">
    <div class="table-responsive">
      <table class="table align-middle mb-0 small">
        <thead class="table-light">
          <tr><th class="ps-3">Date</th><th>Utilisateur</th><th>Action</th><th>Objet</th><th class="pe-3">Détails</th></tr>
        </thead>
        <tbody :class="{ 'opacity-50': loading }">
          <tr v-if="page && !page.content.length"><td colspan="5" class="text-center text-secondary py-5">Aucune entrée.</td></tr>
          <tr v-for="e in page?.content ?? []" :key="e.id">
            <td class="ps-3 text-nowrap">{{ formatDateTime(e.timestamp) }}</td>
            <td class="fw-semibold">{{ e.actor }}</td>
            <td><span class="badge" :class="AUDIT_ACTIONS[e.action]?.badge">{{ AUDIT_ACTIONS[e.action]?.label ?? e.action }}</span></td>
            <td>{{ AUDIT_ENTITIES[e.entityType] ?? e.entityType }}<span v-if="e.entityId" class="text-secondary"> #{{ e.entityId }}</span></td>
            <td class="pe-3 text-secondary">{{ e.details ?? '—' }}</td>
          </tr>
        </tbody>
      </table>
    </div>
    <div v-if="page && page.totalPages > 1" class="card-footer bg-white d-flex justify-content-between align-items-center">
      <span class="small text-secondary">{{ page.totalElements }} entrée(s) · page {{ pageIndex + 1 }} / {{ page.totalPages }}</span>
      <div class="btn-group">
        <button class="btn btn-sm btn-outline-secondary" :disabled="pageIndex === 0" @click="pageIndex--; load()">Précédent</button>
        <button class="btn btn-sm btn-outline-secondary" :disabled="pageIndex >= page.totalPages - 1" @click="pageIndex++; load()">Suivant</button>
      </div>
    </div>
  </div>
</template>
