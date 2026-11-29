<script setup>
import { LEAVE_TYPES, LEAVE_STATUSES, formatDate, todayIso } from '../format'
import { session, isAdmin } from '../auth'

defineProps({
  leaves: { type: Array, required: true },
  showEmployee: Boolean,
  loading: Boolean
})
defineEmits(['approve', 'reject', 'cancel'])

const today = todayIso()
const isOwn = (l) => l.employeeId === session.user?.employeeId
const canCancel = (l) => (isAdmin.value || isOwn(l)) &&
  (l.status === 'PENDING' || (l.status === 'APPROVED' && l.startDate > today))
</script>

<template>
  <div class="table-responsive">
    <table class="table align-middle mb-0">
      <thead class="table-light">
        <tr>
          <th v-if="showEmployee" class="ps-3">Employé</th>
          <th :class="{ 'ps-3': !showEmployee }">Type</th>
          <th>Période</th>
          <th class="text-end">Jours</th>
          <th>Statut</th>
          <th>Détails</th>
          <th class="text-end pe-3">Actions</th>
        </tr>
      </thead>
      <tbody :class="{ 'opacity-50': loading }">
        <tr v-if="!leaves.length">
          <td :colspan="showEmployee ? 7 : 6" class="text-center text-secondary py-5">
            <i class="bi bi-calendar-x fs-2 d-block mb-2"></i>Aucune demande de congé.
          </td>
        </tr>
        <tr v-for="l in leaves" :key="l.id">
          <td v-if="showEmployee" class="ps-3">
            <RouterLink :to="`/employes/${l.employeeId}`" class="fw-semibold text-body text-decoration-none">{{ l.employeeName }}</RouterLink>
            <div class="small text-secondary">{{ l.departmentName ?? '—' }}</div>
          </td>
          <td :class="{ 'ps-3': !showEmployee }">
            <span class="d-inline-flex align-items-center gap-2">
              <span class="leave-type"><i class="bi" :class="LEAVE_TYPES[l.type].icon"></i></span>{{ LEAVE_TYPES[l.type].label }}
            </span>
          </td>
          <td class="text-nowrap">{{ formatDate(l.startDate) }} → {{ formatDate(l.endDate) }}</td>
          <td class="text-end">{{ l.workingDays }}</td>
          <td><span class="badge" :class="LEAVE_STATUSES[l.status].badge">{{ LEAVE_STATUSES[l.status].label }}</span></td>
          <td class="small text-secondary" style="max-width: 260px">
            <div v-if="l.reason" class="text-truncate" :title="l.reason"><i class="bi bi-chat-left-text me-1"></i>{{ l.reason }}</div>
            <div v-if="l.decisionComment" class="text-truncate" :title="l.decisionComment">
              <i class="bi bi-reply me-1"></i>{{ l.decisionComment }}
            </div>
            <div v-if="l.decidedBy && l.status !== 'PENDING'">par {{ l.decidedBy }}</div>
          </td>
          <td class="text-end pe-3 text-nowrap">
            <template v-if="isAdmin && l.status === 'PENDING'">
              <button class="btn btn-sm btn-success me-1" title="Valider" @click="$emit('approve', l)">
                <i class="bi bi-check-lg"></i><span class="visually-hidden">Valider</span>
              </button>
              <button class="btn btn-sm btn-outline-danger me-1" title="Refuser" @click="$emit('reject', l)">
                <i class="bi bi-x-lg"></i><span class="visually-hidden">Refuser</span>
              </button>
            </template>
            <button v-if="canCancel(l)" class="btn btn-sm btn-outline-secondary" title="Annuler la demande" @click="$emit('cancel', l)">
              <i class="bi bi-arrow-counterclockwise"></i><span class="visually-hidden">Annuler</span>
            </button>
          </td>
        </tr>
      </tbody>
    </table>
  </div>
</template>
