<script setup>
import { reactive, ref } from 'vue'
import { announcementsApi, ApiError } from '../api/client'
import { ANNOUNCEMENT_CATEGORIES } from '../format'

const props = defineProps({ announcement: { type: Object, default: null } })
const emit = defineEmits(['saved', 'close'])

const a = props.announcement
const form = reactive({
  title: a?.title ?? '',
  content: a?.content ?? '',
  category: a?.category ?? 'INFO',
  pinned: a?.pinned ?? false
})
const errors = ref({})
const generalError = ref('')
const saving = ref(false)

async function submit() {
  saving.value = true
  errors.value = {}
  generalError.value = ''
  try {
    emit('saved', a ? await announcementsApi.update(a.id, form) : await announcementsApi.create(form))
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
    <div class="modal-dialog modal-lg modal-dialog-centered">
      <form class="modal-content" novalidate @submit.prevent="submit">
        <div class="modal-header">
          <h5 class="modal-title">{{ announcement ? "Modifier l'annonce" : 'Nouvelle annonce' }}</h5>
          <button type="button" class="btn-close" aria-label="Fermer" @click="emit('close')"></button>
        </div>
        <div class="modal-body">
          <div v-if="generalError" class="alert alert-danger py-2">{{ generalError }}</div>
          <div class="mb-3">
            <label class="form-label" for="annTitle">Titre</label>
            <input id="annTitle" v-model="form.title" maxlength="150" class="form-control" :class="{ 'is-invalid': errors.title }">
            <div class="invalid-feedback">{{ errors.title }}</div>
          </div>
          <div class="row g-3 mb-3">
            <div class="col-md-6">
              <label class="form-label" for="annCategory">Catégorie</label>
              <select id="annCategory" v-model="form.category" class="form-select">
                <option v-for="(c, key) in ANNOUNCEMENT_CATEGORIES" :key="key" :value="key">{{ c.label }}</option>
              </select>
            </div>
            <div class="col-md-6 d-flex align-items-end">
              <div class="form-check form-switch mb-2">
                <input id="annPinned" v-model="form.pinned" class="form-check-input" type="checkbox" role="switch">
                <label class="form-check-label" for="annPinned"><i class="bi bi-pin-angle me-1"></i>Épingler en haut du fil</label>
              </div>
            </div>
          </div>
          <div>
            <label class="form-label" for="annContent">Contenu</label>
            <textarea id="annContent" v-model="form.content" rows="7" maxlength="5000" class="form-control"
                      :class="{ 'is-invalid': errors.content }"></textarea>
            <div class="invalid-feedback">{{ errors.content }}</div>
            <div class="form-text text-end">{{ form.content.length }} / 5000</div>
          </div>
        </div>
        <div class="modal-footer">
          <button type="button" class="btn btn-light" @click="emit('close')">Annuler</button>
          <button class="btn btn-primary" :disabled="saving">
            <span v-if="saving" class="spinner-border spinner-border-sm me-1"></span>Publier
          </button>
        </div>
      </form>
    </div>
  </div>
</template>
