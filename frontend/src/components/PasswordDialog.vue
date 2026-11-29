<script setup>
import { reactive, ref } from 'vue'
import { authApi, ApiError } from '../api/client'
import { notify } from '../toast'

const emit = defineEmits(['close'])
const form = reactive({ currentPassword: '', newPassword: '', confirm: '' })
const errors = ref({})
const saving = ref(false)

async function submit() {
  errors.value = {}
  if (form.newPassword !== form.confirm) {
    errors.value = { confirm: 'Les deux mots de passe ne correspondent pas' }
    return
  }
  saving.value = true
  try {
    await authApi.changePassword(form.currentPassword, form.newPassword)
    notify('Mot de passe modifié')
    emit('close')
  } catch (e) {
    if (e instanceof ApiError && Object.keys(e.fieldErrors).length) errors.value = e.fieldErrors
    else errors.value = { currentPassword: e.message }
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
          <h5 class="modal-title">Changer le mot de passe</h5>
          <button type="button" class="btn-close" aria-label="Fermer" @click="emit('close')"></button>
        </div>
        <div class="modal-body">
          <div class="mb-3">
            <label class="form-label" for="pwdCurrent">Mot de passe actuel</label>
            <input id="pwdCurrent" v-model="form.currentPassword" type="password" autocomplete="current-password"
                   class="form-control" :class="{ 'is-invalid': errors.currentPassword }">
            <div class="invalid-feedback">{{ errors.currentPassword }}</div>
          </div>
          <div class="mb-3">
            <label class="form-label" for="pwdNew">Nouveau mot de passe</label>
            <input id="pwdNew" v-model="form.newPassword" type="password" autocomplete="new-password" minlength="8"
                   class="form-control" :class="{ 'is-invalid': errors.newPassword }">
            <div class="invalid-feedback">{{ errors.newPassword }}</div>
            <div class="form-text">8 caractères minimum.</div>
          </div>
          <div>
            <label class="form-label" for="pwdConfirm">Confirmation</label>
            <input id="pwdConfirm" v-model="form.confirm" type="password" autocomplete="new-password"
                   class="form-control" :class="{ 'is-invalid': errors.confirm }">
            <div class="invalid-feedback">{{ errors.confirm }}</div>
          </div>
        </div>
        <div class="modal-footer">
          <button type="button" class="btn btn-light" @click="emit('close')">Annuler</button>
          <button class="btn btn-primary" :disabled="saving">
            <span v-if="saving" class="spinner-border spinner-border-sm me-1"></span>Enregistrer
          </button>
        </div>
      </form>
    </div>
  </div>
</template>
