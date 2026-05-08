<script setup>
import { useRouter } from 'vue-router'
import { useUiStore } from '@/stores/ui'
import { useAuthStore } from '@/stores/auth'

const router = useRouter()
const uiStore = useUiStore()
const authStore = useAuthStore()

function goSearch() {
  router.push('/search')
}

function goNewNote() {
  router.push('/notes/new')
}

function logout() {
  authStore.logout()
  router.push('/login')
}

function onGlobalKeydown(event) {
  if (!(event.ctrlKey && event.key.toLowerCase() === 'k')) {
    return
  }
  const target = event.target
  const tag = target?.tagName?.toLowerCase()
  if (tag === 'input' || tag === 'textarea' || target?.isContentEditable) {
    return
  }
  event.preventDefault()
  goSearch()
}

onMounted(() => {
  window.addEventListener('keydown', onGlobalKeydown)
})

onBeforeUnmount(() => {
  window.removeEventListener('keydown', onGlobalKeydown)
})
</script>

<template>
  <header class="topbar">
    <div class="topbar-left">
      <button class="icon-btn" @click="uiStore.toggleSidebar">☰</button>
      <div class="brand">学迹</div>
    </div>

    <div class="topbar-center">
      <button class="search-box" @click="goSearch">🔍 搜索笔记... <span>Ctrl+K</span></button>
    </div>

    <div class="topbar-right">
      <button class="new-btn" @click="goNewNote">+ 新建笔记</button>
      <button class="icon-btn" title="通知">🔔</button>
      <button class="avatar-btn" @click="logout">退出</button>
    </div>
  </header>
</template>

<style scoped>
.topbar {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  height: 56px;
  z-index: 100;
  background: color-mix(in srgb, var(--bg-secondary) 90%, transparent);
  backdrop-filter: blur(8px);
  border-bottom: 1px solid var(--border);
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 14px;
}

.topbar-left,
.topbar-right {
  display: flex;
  align-items: center;
  gap: 10px;
}

.brand {
  font-family: var(--font-display);
  color: var(--accent);
  font-size: 22px;
  font-weight: 700;
}

.topbar-center {
  flex: 1;
  display: flex;
  justify-content: center;
  padding: 0 24px;
}

.search-box {
  width: min(360px, 100%);
  height: 36px;
  border-radius: var(--radius-lg);
  border: 1px solid var(--border);
  background: var(--bg-tertiary);
  color: var(--text-secondary);
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 0 12px;
  cursor: pointer;
}

.search-box span {
  font-size: 12px;
  color: var(--text-muted);
}

.icon-btn,
.avatar-btn,
.new-btn {
  border: 1px solid var(--border);
  background: var(--bg-card);
  color: var(--text-primary);
  border-radius: var(--radius-md);
  height: 34px;
  padding: 0 10px;
  cursor: pointer;
}

.new-btn {
  background: var(--accent);
  color: #fff;
  border-color: transparent;
}

.avatar-btn:hover,
.icon-btn:hover,
.search-box:hover {
  background: var(--bg-tertiary);
}
</style>
