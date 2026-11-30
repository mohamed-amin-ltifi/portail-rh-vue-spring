<script setup>
import { onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { notificationsApi } from '../api/client'
import { timeAgo } from '../format'

const POLL_MS = 30000
const router = useRouter()
const feed = ref({ unreadCount: 0, items: [] })
let timer

async function load() {
  try {
    feed.value = await notificationsApi.feed()
  } catch { /* keep last state; 401 is handled globally */ }
}

async function open(n) {
  if (!n.read) {
    n.read = true
    feed.value.unreadCount = Math.max(0, feed.value.unreadCount - 1)
    notificationsApi.markRead(n.id).catch(() => {})
  }
  if (n.link) router.push(n.link)
}

async function markAll() {
  await notificationsApi.markAllRead()
  load()
}

onMounted(() => {
  load()
  timer = setInterval(() => { if (!document.hidden) load() }, POLL_MS)
})
onBeforeUnmount(() => clearInterval(timer))
</script>

<template>
  <div class="dropdown">
    <button class="btn btn-link nav-link position-relative px-2" data-bs-toggle="dropdown" data-bs-auto-close="outside"
            aria-expanded="false" :aria-label="`Notifications (${feed.unreadCount} non lues)`" @click="load">
      <i class="bi bi-bell fs-5"></i>
      <span v-if="feed.unreadCount" class="position-absolute top-0 start-100 translate-middle badge rounded-pill bg-danger">
        {{ feed.unreadCount > 9 ? '9+' : feed.unreadCount }}
      </span>
    </button>
    <div class="dropdown-menu dropdown-menu-end p-0 notif-menu">
      <div class="d-flex justify-content-between align-items-center px-3 py-2 border-bottom">
        <span class="fw-semibold">Notifications</span>
        <button v-if="feed.unreadCount" class="btn btn-link btn-sm p-0 text-decoration-none" @click="markAll">Tout marquer comme lu</button>
      </div>
      <div v-if="!feed.items.length" class="text-center text-secondary small py-4">
        <i class="bi bi-bell-slash d-block fs-4 mb-1"></i>Aucune notification
      </div>
      <div v-else class="notif-list">
        <button v-for="n in feed.items" :key="n.id" class="dropdown-item d-flex gap-2 py-2 text-wrap"
                :class="{ unread: !n.read }" @click="open(n)">
          <span class="notif-dot mt-2" :class="n.read ? 'invisible' : ''"></span>
          <span>
            <span class="d-block small">{{ n.message }}</span>
            <span class="d-block small text-secondary">{{ timeAgo(n.createdAt) }}</span>
          </span>
        </button>
      </div>
    </div>
  </div>
</template>
