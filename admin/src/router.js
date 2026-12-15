import { createRouter, createWebHistory } from 'vue-router'
import { auth } from './store'
import Layout from './layout/Layout.vue'

const routes = [
  { path: '/login', component: () => import('./views/Login.vue') },
  {
    path: '/',
    component: Layout,
    redirect: '/dashboard',
    children: [
      { path: 'dashboard', name: 'dashboard', component: () => import('./views/Dashboard.vue'), meta: { title: '经营看板' } },
      { path: 'products', name: 'products', component: () => import('./views/Products.vue'), meta: { title: '商品管理' } },
      { path: 'cabinets', name: 'cabinets', component: () => import('./views/Cabinets.vue'), meta: { title: '柜机与二维码' } },
      { path: 'orders', name: 'orders', component: () => import('./views/Orders.vue'), meta: { title: '订单管理' } },
      { path: 'stock', name: 'stock', component: () => import('./views/Stock.vue'), meta: { title: '库存与流水' } },
      { path: 'dividend', name: 'dividend', component: () => import('./views/Dividend.vue'), meta: { title: '分红结算' } },
      { path: 'ai', name: 'ai', component: () => import('./views/Ai.vue'), meta: { title: 'AI 补货建议' } }
    ]
  }
]

const router = createRouter({ history: createWebHistory(), routes })

router.beforeEach((to) => {
  if (to.path !== '/login' && !auth.token) return '/login'
  if (to.path === '/login' && auth.token) return '/dashboard'
  return true
})

export default router
