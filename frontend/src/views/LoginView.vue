<script setup>
import { ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { authApi } from '../api/client'
import { setSession } from '../auth'

const route = useRoute()
const router = useRouter()
const username = ref('')
const password = ref('')
const error = ref(route.query.expired ? 'Votre session a expiré, veuillez vous reconnecter.' : '')
const loading = ref(false)

async function submit() {
  loading.value = true
  error.value = ''
  try {
    setSession(await authApi.login(username.value, password.value))
    const redirect = typeof route.query.redirect === 'string' && route.query.redirect.startsWith('/') ? route.query.redirect : '/'
    router.replace(redirect)
  } catch (e) {
    error.value = e.status === 401 || e.status === 400 ? 'Identifiant ou mot de passe incorrect' : 'Impossible de joindre le serveur'
  } finally {
    loading.value = false
  }
}

function fill(u, p) {
  username.value = u
  password.value = p
}
</script>

<template>
  <div class="login-page d-flex align-items-center justify-content-center p-3">
    <div class="card login-card w-100 shadow-lg">
      <div class="card-body p-4 p-md-5">
        <div class="text-center mb-4">
          <span class="logo d-inline-grid mb-3" style="width:48px;height:48px;border-radius:12px;background:var(--portal-primary);color:#fff;place-items:center;font-size:1.4rem">
            <i class="bi bi-buildings"></i>
          </span>
          <h1 class="h4 mb-1">Portail RH</h1>
          <p class="text-secondary mb-0">Connectez-vous à votre espace</p>
        </div>

        <div v-if="error" class="alert alert-danger py-2 small" role="alert">{{ error }}</div>

        <form novalidate @submit.prevent="submit">
          <div class="mb-3">
            <label class="form-label" for="username">Identifiant</label>
            <input id="username" v-model="username" class="form-control" autocomplete="username" required autofocus>
          </div>
          <div class="mb-4">
            <label class="form-label" for="password">Mot de passe</label>
            <input id="password" v-model="password" type="password" class="form-control" autocomplete="current-password" required>
          </div>
          <button class="btn btn-primary w-100" :disabled="loading || !username || !password">
            <span v-if="loading" class="spinner-border spinner-border-sm me-1"></span>Se connecter
          </button>
        </form>

        <div class="border-top mt-4 pt-3 small text-secondary">
          <div class="fw-semibold mb-2">Comptes de démonstration</div>
          <button type="button" class="btn btn-sm btn-outline-secondary me-2 mb-1" @click="fill('admin', 'admin123')">
            <i class="bi bi-shield-lock me-1"></i>Admin RH
          </button>
          <button type="button" class="btn btn-sm btn-outline-secondary mb-1" @click="fill('sarah.benali', 'employe123')">
            <i class="bi bi-person me-1"></i>Employée
          </button>
        </div>
      </div>
    </div>
  </div>
</template>
