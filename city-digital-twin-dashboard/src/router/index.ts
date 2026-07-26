import { createRouter, createWebHistory } from 'vue-router'
import Layout from '@/layout/index.vue'
import { hasAuthToken } from '@/utils/token'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/login',
      name: 'Login',
      component: () => import('@/views/Login.vue'),
      meta: { public: true, title: '登录' },
    },
    {
      path: '/',
      component: Layout,
      redirect: '/dashboard',
      children: [
        {
          path: 'dashboard',
          name: 'Dashboard',
          component: () => import('@/views/MainDashboard.vue'),
          meta: { title: '驾驶舱' },
        },
        {
          path: 'feedbacks',
          name: 'Feedbacks',
          component: () => import('@/views/FeedbackManage.vue'),
          meta: { title: '反馈工单' },
        },
        {
          path: 'config',
          name: 'Config',
          component: () => import('@/views/ConfigManage.vue'),
          meta: { title: '系统配置' },
        },
        {
          path: 'data-import',
          name: 'DataImport',
          component: () => import('@/views/DataImport.vue'),
          meta: { title: '数据导入' },
        },
        {
          path: 'logs',
          name: 'Logs',
          component: () => import('@/views/OperationLogs.vue'),
          meta: { title: '操作日志' },
        },
      ],
    },
  ],
})

router.beforeEach((to, _from, next) => {
  if (to.meta.public) {
    if (to.path === '/login' && hasAuthToken()) {
      next('/dashboard')
      return
    }
    next()
    return
  }
  if (!hasAuthToken()) {
    next({ path: '/login', query: { redirect: to.fullPath } })
    return
  }
  next()
})

export default router
