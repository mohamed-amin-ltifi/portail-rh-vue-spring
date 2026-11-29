import { reactive } from 'vue'

export const toasts = reactive([])
let nextId = 1

export function notify(message, variant = 'success') {
  const id = nextId++
  toasts.push({ id, message, variant })
  setTimeout(() => {
    const i = toasts.findIndex((t) => t.id === id)
    if (i >= 0) toasts.splice(i, 1)
  }, 3500)
}
