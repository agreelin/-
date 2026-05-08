<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import AppLayout from '@/layouts/AppLayout.vue'
import AdminLayout from '@/layouts/AdminLayout.vue'
import AuthLayout from '@/layouts/AuthLayout.vue'
import BlankLayout from '@/layouts/BlankLayout.vue'
import { useThemeStore } from '@/stores/theme'
import { useAuthStore } from '@/stores/auth'
import { getUserInfo } from '@/api/user'

const route = useRoute()
const themeStore = useThemeStore()
const authStore = useAuthStore()

themeStore.initTheme()

async function initAuth() {
  if (!authStore.token) {
    return
  }
  try {
    const response = await getUserInfo()
    if (response.code === 200) {
      authStore.setUserInfo(response.data || null)
    } else {
      authStore.logout()
    }
  } catch {
    authStore.logout()
  }
}

initAuth()

const layoutComponent = computed(() => {
  const layout = route.meta.layout || 'app'
  if (layout === 'auth') {
    return AuthLayout
  }
  if (layout === 'admin') {
    return AdminLayout
  }
  if (layout === 'blank') {
    return BlankLayout
  }
  return AppLayout
})
</script>

<template>
  <component :is="layoutComponent" />
</template>
