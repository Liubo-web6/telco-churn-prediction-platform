import { createRouter, createWebHistory } from 'vue-router'

const routes = [
  {
    path: '/login',
    name: 'login',
    component: () => import('../views/Login.vue'),
    meta: { public: true, title: '登录' },
  },
  {
    path: '/',
    component: () => import('../layouts/MainLayout.vue'),
    redirect: '/dashboard',
    children: [
      { path: 'dashboard', name: 'dashboard', component: () => import('../views/Dashboard.vue'), meta: { title: '首页看板' } },
      { path: 'risk', name: 'risk', component: () => import('../views/RiskList.vue'), meta: { title: '风险名单' } },
      { path: 'predict', name: 'predict', component: () => import('../views/Predict.vue'), meta: { title: '流失预测' } },
      { path: 'model', name: 'model', component: () => import('../views/ModelInfo.vue'), meta: { title: '模型信息' } },
    ],
  },
  { path: '/:pathMatch(.*)*', redirect: '/dashboard' },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

// 未登录跳登录页；已登录访问登录页直接进看板
router.beforeEach((to) => {
  const token = localStorage.getItem('churn_token')
  if (!to.meta.public && !token) return { path: '/login', query: { redirect: to.fullPath } }
  if (to.path === '/login' && token) return '/dashboard'
})

export default router
