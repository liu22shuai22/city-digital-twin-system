import { createRouter, createWebHistory } from 'vue-router'
import type { RouteLocationNormalized, RouteRecordRaw } from 'vue-router'
import Layout from '@/views/Layout.vue'
import { hasAuthToken } from '@/utils/token'

const PUBLIC_PATHS = ['/login', '/register']

const routes: Array<RouteRecordRaw> = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/Login.vue'),
    meta: { title: '登录', public: true },
  },
  {
    path: '/register',
    name: 'Register',
    component: () => import('@/views/Register.vue'),
    meta: { title: '注册', public: true },
  },
  {
    path: '/',
    component: Layout,
    redirect: '/home',
    children: [
      {
        path: 'home',
        name: 'Home',
        component: () => import('@/views/Home.vue'),
        meta: { title: '附近活力' },
      },
      {
        path: 'life-circle',
        name: 'LifeCircle',
        component: () => import('@/views/LifeCircle.vue'),
        meta: { title: '生活圈' },
      },
      {
        path: 'feedback',
        name: 'Feedback',
        component: () => import('@/views/Feedback.vue'),
        meta: { title: '提建议' },
      },
      {
        path: '/profile',
        name: 'Profile',
        component: () => import('@/views/Profile.vue'),
        meta: { title: '我的' },
      },
      {
        path: '/photo',
        name: 'Photo',
        component: () => import('@/views/Photo.vue'),
        meta: { title: '随手拍' },
      },
    ],
  },
  {
    path: '/photo-history',
    name: 'PhotoHistory',
    component: () => import('@/views/PhotoHistory.vue'),
    meta: { title: '我的街拍' },
  },
  {
    path: '/scenario/:id',
    name: 'ScenarioDetail',
    component: () => import('@/views/ScenarioDetail.vue'),
    meta: { title: '方案详情' },
  },
  {
    path: '/feedback/:id',
    name: 'FeedbackDetail',
    component: () => import('@/views/FeedbackDetail.vue'),
    meta: { title: '反馈详情' },
  },
  {
    path: '/profile/settings',
    name: 'ProfileSettings',
    component: () => import('@/views/ProfileSettings.vue'),
    meta: { title: '个人设置' },
  },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

router.beforeEach((to: RouteLocationNormalized) => {
  const isPublic = PUBLIC_PATHS.includes(to.path)
  const loggedIn = hasAuthToken()

  if (!isPublic && !loggedIn) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }

  if (isPublic && loggedIn) {
    return { path: '/' }
  }

  return true
})

export default router
