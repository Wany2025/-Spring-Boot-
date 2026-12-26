import { createRouter, createWebHashHistory, type RouteRecordRaw } from 'vue-router'
import { useUserStore } from '@/stores/user'

const routes: RouteRecordRaw[] = [
  { path: '/login', name: 'Login', component: () => import('@/views/Login.vue') },
  {
    path: '/',
    component: () => import('@/views/Layout.vue'),
    redirect: '/home',
    children: [
      { path: 'home', name: 'Home', component: () => import('@/views/Home.vue') },
      { path: 'spaces', name: 'SpaceList', component: () => import('@/views/SpaceList.vue') },
      { path: 'spaces/:id', name: 'SpaceDetail', component: () => import('@/views/SpaceDetail.vue') },
      { path: 'documents/:id/edit', name: 'DocEditor', component: () => import('@/views/DocEditor.vue') },
      { path: 'documents/:id', name: 'DocDetail', component: () => import('@/views/DocDetail.vue') },
      { path: 'search', name: 'Search', component: () => import('@/views/SearchResult.vue') },
      { path: 'rag', name: 'Rag', component: () => import('@/views/RagChat.vue') },
      { path: 'profile', name: 'Profile', component: () => import('@/views/Profile.vue') },
      { path: 'favorites', name: 'Favorites', component: () => import('@/views/Favorites.vue') },
      { path: 'admin', name: 'AdminDashboard', component: () => import('@/views/admin/Dashboard.vue'), meta: { requiresAdmin: true } },
      { path: 'admin/users', name: 'AdminUsers', component: () => import('@/views/admin/Users.vue'), meta: { requiresAdmin: true } },
      { path: 'admin/departments', name: 'AdminDepartments', component: () => import('@/views/admin/Departments.vue'), meta: { requiresAdmin: true } },
      { path: 'admin/spaces', name: 'AdminSpaces', component: () => import('@/views/admin/Spaces.vue'), meta: { requiresAdmin: true } },
      { path: 'admin/documents', name: 'AdminDocuments', component: () => import('@/views/admin/Documents.vue'), meta: { requiresAdmin: true } },
      { path: 'admin/login-logs', name: 'AdminLoginLogs', component: () => import('@/views/admin/LoginLogs.vue'), meta: { requiresAdmin: true } }
    ]
  }
]

const router = createRouter({
  history: createWebHashHistory(),
  routes
})

router.beforeEach((to) => {
  const store = useUserStore()
  store.restoreUser()
  if (to.name !== 'Login' && !store.isLoggedIn()) {
    return { name: 'Login' }
  }
  if (to.name === 'Login' && store.isLoggedIn()) {
    return { name: 'Home' }
  }
  // 后台管理路由：非 ADMIN 直接送回首页
  if (to.meta?.requiresAdmin && store.user?.role !== 'ADMIN') {
    return { name: 'Home' }
  }
  return true
})

export default router
