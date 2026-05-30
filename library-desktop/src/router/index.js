import { createRouter, createWebHashHistory } from 'vue-router'

const routes = [
  { path: '/login', name: 'login', component: () => import('../views/Login.vue') },
  { path: '/register', name: 'register', component: () => import('../views/Register.vue') },
  { path: '/', name: 'dashboard', component: () => import('../views/Dashboard.vue'), meta: { requiresAuth: true } },
  { path: '/books', name: 'books', component: () => import('../views/Books.vue'), meta: { requiresAuth: true } },
  { path: '/readers', name: 'readers', component: () => import('../views/Readers.vue'), meta: { requiresAuth: true } },
  { path: '/borrows', name: 'borrows', component: () => import('../views/BorrowRecords.vue'), meta: { requiresAuth: true } }
]

const router = createRouter({
  history: createWebHashHistory(),
  routes
})

router.beforeEach((to) => {
  const token = localStorage.getItem('token')
  if (to.meta.requiresAuth && !token) {
    return '/login'
  }
  if ((to.path === '/login' || to.path === '/register') && token) {
    return '/'
  }
  return true
})

export default router
