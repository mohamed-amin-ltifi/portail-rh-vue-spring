<script setup>
import { ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { toasts } from './toast'
import { session, isAdmin, clearSession } from './auth'
import PasswordDialog from './components/PasswordDialog.vue'
import NotificationBell from './components/NotificationBell.vue'

const route = useRoute()
const router = useRouter()
const showPassword = ref(false)

function logout() {
  clearSession()
  router.push({ name: 'login' })
}
</script>

<template>
  <nav v-if="!route.meta.public" class="navbar navbar-expand-lg bg-white border-bottom sticky-top">
    <div class="container">
      <RouterLink class="navbar-brand d-flex align-items-center gap-2 fw-semibold" to="/">
        <span class="logo"><i class="bi bi-buildings"></i></span> Portail RH
      </RouterLink>
      <button class="navbar-toggler" type="button" data-bs-toggle="collapse" data-bs-target="#mainNav"
              aria-controls="mainNav" aria-expanded="false" aria-label="Menu">
        <span class="navbar-toggler-icon"></span>
      </button>
      <div id="mainNav" class="collapse navbar-collapse">
        <ul class="navbar-nav ms-auto align-items-lg-center">
          <li class="nav-item">
            <RouterLink class="nav-link" exact-active-class="active fw-semibold" to="/">
              <i class="bi bi-house me-1"></i>Accueil
            </RouterLink>
          </li>
          <li class="nav-item">
            <RouterLink class="nav-link" active-class="active fw-semibold" to="/employes">
              <i class="bi bi-people me-1"></i>Employés
            </RouterLink>
          </li>
          <li class="nav-item">
            <RouterLink class="nav-link" active-class="active fw-semibold" to="/departements">
              <i class="bi bi-diagram-3 me-1"></i>Départements
            </RouterLink>
          </li>
          <li class="nav-item">
            <RouterLink class="nav-link" active-class="active fw-semibold" to="/conges">
              <i class="bi bi-calendar-check me-1"></i>Congés
            </RouterLink>
          </li>
          <li class="nav-item">
            <RouterLink class="nav-link" active-class="active fw-semibold" to="/calendrier">
              <i class="bi bi-calendar3 me-1"></i>Calendrier
            </RouterLink>
          </li>
          <li class="nav-item">
            <RouterLink class="nav-link" active-class="active fw-semibold" to="/annonces">
              <i class="bi bi-megaphone me-1"></i>Annonces
            </RouterLink>
          </li>
          <li class="nav-item ms-lg-2">
            <NotificationBell :key="session.user?.username" />
          </li>
          <li class="nav-item dropdown ms-lg-1">
            <button class="nav-link dropdown-toggle d-flex align-items-center gap-2" data-bs-toggle="dropdown" aria-expanded="false">
              <span class="avatar avatar-sm bg-primary">{{ session.user?.displayName?.[0] }}</span>
              <span class="text-start lh-sm">
                <span class="d-block small fw-semibold">{{ session.user?.displayName }}</span>
                <span class="d-block small text-secondary">{{ isAdmin ? 'Administrateur RH' : 'Employé' }}</span>
              </span>
            </button>
            <ul class="dropdown-menu dropdown-menu-end">
              <li v-if="session.user?.employeeId">
                <RouterLink class="dropdown-item" :to="`/employes/${session.user.employeeId}`"><i class="bi bi-person me-2"></i>Ma fiche</RouterLink>
              </li>
              <li><button class="dropdown-item" @click="showPassword = true"><i class="bi bi-key me-2"></i>Changer le mot de passe</button></li>
              <template v-if="isAdmin">
                <li><hr class="dropdown-divider"></li>
                <li><h6 class="dropdown-header">Administration</h6></li>
                <li><RouterLink class="dropdown-item" to="/journal"><i class="bi bi-journal-text me-2"></i>Journal d'audit</RouterLink></li>
                <li><a class="dropdown-item" href="/swagger-ui.html" target="_blank" rel="noopener"><i class="bi bi-code-slash me-2"></i>Documentation API</a></li>
              </template>
              <li><hr class="dropdown-divider"></li>
              <li><button class="dropdown-item text-danger" @click="logout"><i class="bi bi-box-arrow-right me-2"></i>Déconnexion</button></li>
            </ul>
          </li>
        </ul>
      </div>
    </div>
  </nav>

  <main :class="route.meta.public ? '' : 'container py-4'">
    <RouterView :key="route.fullPath.split('?')[0]" />
  </main>

  <PasswordDialog v-if="showPassword" @close="showPassword = false" />

  <div class="toast-container position-fixed bottom-0 end-0 p-3">
    <div v-for="t in toasts" :key="t.id" class="toast show align-items-center border-0"
         :class="`text-bg-${t.variant}`" role="status" aria-live="polite">
      <div class="d-flex">
        <div class="toast-body">{{ t.message }}</div>
      </div>
    </div>
  </div>
</template>
