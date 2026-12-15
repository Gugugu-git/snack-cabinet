import { createRouter, createWebHistory } from 'vue-router'
import { auth } from './store'

const routes = [
  { path: '/', redirect: '/s/qrc_cab502_2026' },
  { path: '/login', name: 'login', component: () => import('./views/Login.vue'), meta: { public: true } },
  { path: '/s/:token', name: 'shop', component: () => import('./views/Shop.vue'), meta: { public: true } },
  { path: '/pay/:orderNo', name: 'pay', component: () => import('./views/Pay.vue') },
  { path: '/result/:orderNo', name: 'result', component: () => import('./views/PayResult.vue') },
  { path: '/orders', name: 'orders', component: () => import('./views/Orders.vue') },
  { path: '/orders/:orderNo', name: 'order-detail', component: () => import('./views/OrderDetail.vue') },
  { path: '/notices', name: 'notices', component: () => import('./views/Notices.vue') },
  { path: '/profile', name: 'profile', component: () => import('./views/Profile.vue') }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior: () => ({ top: 0 })
})

router.beforeEach((to) => {
  if (!to.meta.public && !auth.token) {
    return { name: 'login', query: { redirect: to.fullPath } }
  }
  if (to.name === 'login' && auth.token) {
    return { name: 'orders' }
  }
  return true
})

export default router
