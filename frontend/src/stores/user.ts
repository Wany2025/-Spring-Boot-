import { defineStore } from 'pinia'
import { ref } from 'vue'
import { authApi } from '@/api'
import type { UserVO } from '@/api/types'

export const useUserStore = defineStore('user', () => {
  const token = ref<string>(localStorage.getItem('kb_token') || '')
  const user = ref<UserVO | null>(null)

  function restoreUser() {
    const raw = localStorage.getItem('kb_user')
    if (raw) {
      try {
        user.value = JSON.parse(raw)
      } catch {
        user.value = null
      }
    }
  }

  async function login(username: string, password: string) {
    const res = await authApi.login({ username, password })
    token.value = res.token
    user.value = res.user
    localStorage.setItem('kb_token', res.token)
    localStorage.setItem('kb_user', JSON.stringify(res.user))
  }

  async function fetchMe() {
    try {
      user.value = await authApi.me()
      localStorage.setItem('kb_user', JSON.stringify(user.value))
    } catch {
      logout()
    }
  }

  function logout() {
    token.value = ''
    user.value = null
    localStorage.removeItem('kb_token')
    localStorage.removeItem('kb_user')
  }

  function isLoggedIn() {
    return !!token.value
  }

  return { token, user, login, fetchMe, logout, isLoggedIn, restoreUser }
})
