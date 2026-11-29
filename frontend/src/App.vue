<script setup>
import { toasts } from './toast'
</script>

<template>
  <nav class="navbar navbar-expand-md bg-white border-bottom sticky-top">
    <div class="container">
      <RouterLink class="navbar-brand d-flex align-items-center gap-2 fw-semibold" to="/">
        <span class="logo"><i class="bi bi-buildings"></i></span> Portail RH
      </RouterLink>
      <button class="navbar-toggler" type="button" data-bs-toggle="collapse" data-bs-target="#mainNav"
              aria-controls="mainNav" aria-expanded="false" aria-label="Menu">
        <span class="navbar-toggler-icon"></span>
      </button>
      <div id="mainNav" class="collapse navbar-collapse">
        <ul class="navbar-nav ms-auto">
          <li class="nav-item">
            <RouterLink class="nav-link" active-class="active fw-semibold" exact-active-class="active" to="/">
              <i class="bi bi-speedometer2 me-1"></i>Tableau de bord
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
        </ul>
      </div>
    </div>
  </nav>

  <main class="container py-4">
    <RouterView />
  </main>

  <div class="toast-container position-fixed bottom-0 end-0 p-3">
    <div v-for="t in toasts" :key="t.id" class="toast show align-items-center border-0"
         :class="`text-bg-${t.variant}`" role="status" aria-live="polite">
      <div class="d-flex">
        <div class="toast-body">{{ t.message }}</div>
      </div>
    </div>
  </div>
</template>
