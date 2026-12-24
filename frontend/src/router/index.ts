import { createRouter, createWebHashHistory, type RouteRecordRaw } from 'vue-router'
import { useUserStore } from '@/stores/user'

const routes: RouteRecordRaw[] = [
  { path: '/login', name: 'Login', component: () => import('@/views/Login.vue') },
  {
    path: '/',
    component: () => import('@/views/Layout.vue'),
    redirect: '/spaces',
    children: [
      { path: 'spaces', name: 'SpaceList', component: () => import('@/views/SpaceList.vue') },
      { path: 'spaces/:id', name: 'SpaceDetail', component: () => import('@/views/SpaceDetail.vue') },
      { path: 'documents/:id/edit', name: 'DocEditor', component: () => import('@/views/DocEditor.vue') },
      { path: 'documents/:id', name: 'DocDetail', component: () => import('@/views/DocDetail.vue') },
      { path: 'search', name: 'Search', component: () => import('@/views/SearchResult.vue') },
      { path: 'rag', name: 'Rag', component: () => import('@/views/RagChat.vue') },
      { path: 'profile', name: 'Profile', component: () => import('@/views/Profile.vue') }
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
    return { name: 'SpaceList' }
  }
  return true
})

export default router
