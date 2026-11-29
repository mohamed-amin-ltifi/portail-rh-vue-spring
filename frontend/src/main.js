import { createApp } from 'vue'
import { createRouter, createWebHistory } from 'vue-router'
import 'bootstrap/dist/css/bootstrap.min.css'
import 'bootstrap-icons/font/bootstrap-icons.css'
import 'bootstrap/dist/js/bootstrap.bundle.min.js'
import './style.css'

import App from './App.vue'
import DashboardView from './views/DashboardView.vue'
import EmployeesView from './views/EmployeesView.vue'
import DepartmentsView from './views/DepartmentsView.vue'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/', name: 'dashboard', component: DashboardView, meta: { title: 'Tableau de bord' } },
    { path: '/employes', name: 'employees', component: EmployeesView, meta: { title: 'Employés' } },
    { path: '/departements', name: 'departments', component: DepartmentsView, meta: { title: 'Départements' } }
  ]
})

router.afterEach((to) => {
  document.title = `${to.meta.title} · Portail RH`
})

createApp(App).use(router).mount('#app')
