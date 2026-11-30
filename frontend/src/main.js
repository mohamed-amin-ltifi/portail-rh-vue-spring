import { createApp } from 'vue'
import { createRouter, createWebHistory } from 'vue-router'
import 'bootstrap/dist/css/bootstrap.min.css'
import 'bootstrap-icons/font/bootstrap-icons.css'
import 'bootstrap/dist/js/bootstrap.bundle.min.js'
import './style.css'

import App from './App.vue'
import LoginView from './views/LoginView.vue'
import DashboardView from './views/DashboardView.vue'
import EmployeesView from './views/EmployeesView.vue'
import EmployeeDetailView from './views/EmployeeDetailView.vue'
import DepartmentsView from './views/DepartmentsView.vue'
import LeavesView from './views/LeavesView.vue'
import CalendarView from './views/CalendarView.vue'
import AnnouncementsView from './views/AnnouncementsView.vue'
import AuditView from './views/AuditView.vue'
import { isAuthenticated, isAdmin } from './auth'
import { setUnauthorizedHandler } from './api/client'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/connexion', name: 'login', component: LoginView, meta: { title: 'Connexion', public: true } },
    { path: '/', name: 'dashboard', component: DashboardView, meta: { title: 'Tableau de bord' } },
    { path: '/employes', name: 'employees', component: EmployeesView, meta: { title: 'Employés' } },
    { path: '/employes/:id', name: 'employee', component: EmployeeDetailView, props: true, meta: { title: 'Fiche employé' } },
    { path: '/departements', name: 'departments', component: DepartmentsView, meta: { title: 'Départements' } },
    { path: '/conges', name: 'leaves', component: LeavesView, meta: { title: 'Congés' } },
    { path: '/calendrier', name: 'calendar', component: CalendarView, meta: { title: 'Calendrier des absences' } },
    { path: '/annonces', name: 'announcements', component: AnnouncementsView, meta: { title: 'Annonces' } },
    { path: '/journal', name: 'audit', component: AuditView, meta: { title: "Journal d'audit", admin: true } },
    { path: '/:pathMatch(.*)*', redirect: '/' }
  ]
})

router.beforeEach((to) => {
  if (!to.meta.public && !isAuthenticated.value) {
    return { name: 'login', query: to.fullPath !== '/' ? { redirect: to.fullPath } : {} }
  }
  if (to.name === 'login' && isAuthenticated.value) return { name: 'dashboard' }
  if (to.meta.admin && !isAdmin.value) return { name: 'dashboard' }
})

router.afterEach((to) => {
  document.title = `${to.meta.title} · Portail RH`
})

setUnauthorizedHandler(() => {
  router.push({ name: 'login', query: { expired: '1', redirect: router.currentRoute.value.fullPath } })
})

createApp(App).use(router).mount('#app')
