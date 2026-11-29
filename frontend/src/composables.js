import { ref } from 'vue'
import { leavesApi } from './api/client'
import { notify } from './toast'

/** Shared approve / reject / cancel handling for leave lists. */
export function useLeaveActions(reload) {
  const decision = ref(null) // { leave, approve }
  const busy = ref(false)

  async function decide(comment) {
    busy.value = true
    const { leave, approve } = decision.value
    try {
      await (approve ? leavesApi.approve(leave.id, comment || null) : leavesApi.reject(leave.id, comment || null))
      notify(approve ? `Demande de ${leave.employeeName} validée` : `Demande de ${leave.employeeName} refusée`,
        approve ? 'success' : 'secondary')
      decision.value = null
      reload()
    } catch (e) {
      notify(e.message, 'danger')
    } finally {
      busy.value = false
    }
  }

  async function cancel(leave) {
    if (!confirm('Annuler cette demande de congé ?')) return
    try {
      await leavesApi.cancel(leave.id)
      notify('Demande annulée', 'secondary')
      reload()
    } catch (e) {
      notify(e.message, 'danger')
    }
  }

  return { decision, busy, decide, cancel }
}
