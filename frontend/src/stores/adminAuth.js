import { defineStore } from 'pinia'
import { computed, ref } from 'vue'

export const useAdminAuthStore = defineStore('adminAuth', () => {
  const token = ref(localStorage.getItem('xueji_admin_token') || '')
  const userInfo = ref(null)

  const isLoggedIn = computed(() => Boolean(token.value))

  function setToken(value) {
    token.value = value
    if (value) {
      localStorage.setItem('xueji_admin_token', value)
    } else {
      localStorage.removeItem('xueji_admin_token')
    }
  }

  function setUserInfo(value) {
    userInfo.value = value
  }

  function logout() {
    setToken('')
    userInfo.value = null
  }

  return { token, userInfo, isLoggedIn, setToken, setUserInfo, logout }
})
