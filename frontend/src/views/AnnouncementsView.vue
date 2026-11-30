<script setup>
import { onMounted, ref, watch } from 'vue'
import { announcementsApi } from '../api/client'
import { isAdmin } from '../auth'
import { ANNOUNCEMENT_CATEGORIES } from '../format'
import { notify } from '../toast'
import AnnouncementCard from '../components/AnnouncementCard.vue'
import AnnouncementForm from '../components/AnnouncementForm.vue'
import ConfirmDialog from '../components/ConfirmDialog.vue'

const page = ref(null)
const category = ref(null)
const pageIndex = ref(0)
const error = ref('')
const editing = ref(undefined)
const toDelete = ref(null)
const deleting = ref(false)

async function load() {
  try {
    page.value = await announcementsApi.feed({ category: category.value, page: pageIndex.value, size: 9 })
    error.value = ''
  } catch (e) {
    error.value = e.message
  }
}

watch(category, () => { pageIndex.value = 0; load() })

function onSaved() {
  notify(editing.value ? 'Annonce mise à jour' : 'Annonce publiée')
  editing.value = undefined
  load()
}

async function confirmDelete() {
  deleting.value = true
  try {
    await announcementsApi.remove(toDelete.value.id)
    notify('Annonce supprimée', 'secondary')
    toDelete.value = null
    load()
  } catch (e) {
    notify(e.message, 'danger')
  } finally {
    deleting.value = false
  }
}

onMounted(load)
</script>

<template>
  <div class="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-4">
    <div>
      <h1 class="h3 mb-1">Annonces</h1>
      <p class="text-secondary mb-0">Actualités et informations de l'entreprise</p>
    </div>
    <button v-if="isAdmin" class="btn btn-primary" @click="editing = null"><i class="bi bi-megaphone me-1"></i>Nouvelle annonce</button>
  </div>

  <div class="d-flex flex-wrap gap-2 mb-3" role="group" aria-label="Filtrer par catégorie">
    <button class="btn btn-sm rounded-pill" :class="category === null ? 'btn-primary' : 'btn-outline-secondary'" @click="category = null">Toutes</button>
    <button v-for="(c, key) in ANNOUNCEMENT_CATEGORIES" :key="key" class="btn btn-sm rounded-pill"
            :class="category === key ? 'btn-primary' : 'btn-outline-secondary'" @click="category = key">
      <i class="bi me-1" :class="c.icon"></i>{{ c.label }}
    </button>
  </div>

  <div v-if="error" class="alert alert-danger">{{ error }}</div>
  <div v-else-if="!page" class="text-center py-5"><div class="spinner-border text-primary"></div></div>
  <div v-else-if="!page.content.length" class="card card-body text-center text-secondary py-5">
    <i class="bi bi-megaphone fs-2 d-block mb-2"></i>Aucune annonce pour le moment.
  </div>
  <div v-else class="row g-3">
    <div v-for="a in page.content" :key="a.id" class="col-md-6 col-xl-4">
      <AnnouncementCard :announcement="a" :editable="isAdmin" @edit="editing = a" @delete="toDelete = a" />
    </div>
  </div>

  <div v-if="page && page.totalPages > 1" class="d-flex justify-content-center gap-2 mt-4">
    <button class="btn btn-sm btn-outline-secondary" :disabled="pageIndex === 0" @click="pageIndex--; load()">Précédent</button>
    <span class="small text-secondary align-self-center">Page {{ pageIndex + 1 }} / {{ page.totalPages }}</span>
    <button class="btn btn-sm btn-outline-secondary" :disabled="pageIndex >= page.totalPages - 1" @click="pageIndex++; load()">Suivant</button>
  </div>

  <AnnouncementForm v-if="editing !== undefined" :announcement="editing" @close="editing = undefined" @saved="onSaved" />
  <ConfirmDialog v-if="toDelete" title="Supprimer l'annonce" :busy="deleting"
                 :message="`Supprimer « ${toDelete.title} » ?`" @cancel="toDelete = null" @confirm="confirmDelete" />
</template>
