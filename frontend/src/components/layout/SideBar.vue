<script setup>
import { computed } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useUiStore } from '@/stores/ui'
import { useThemeStore } from '@/stores/theme'
import { useAuthStore } from '@/stores/auth'
import ThemePanel from './ThemePanel.vue'

const route = useRoute()
const router = useRouter()
const uiStore = useUiStore()
const themeStore = useThemeStore()
const authStore = useAuthStore()

const menus = [
  { path: '/home', label: '首页', icon: '🏠' },
  { path: '/notes', label: '所有笔记', icon: '📝' },
  { path: '/favorites', label: '收藏笔记', icon: '★' },
  { path: '/trash', label: '回收站', icon: '🗑️' },
  { path: '/graph', label: '知识图谱', icon: '🕸️' },
  { path: '/search', label: '笔记搜索', icon: '🔎' },
  { path: '/web-search', label: '网页搜索', icon: '🌐' },
  { path: '/settings', label: '设置', icon: '⚙️' },
]

const isCollapsed = computed(() => uiStore.sidebarCollapsed)
const displayName = computed(() => authStore.userInfo?.nickname || authStore.userInfo?.username || '学习者')
const displayAvatar = computed(() => authStore.userInfo?.avatar || '')

function go(path) {
  router.push(path)
}
</script>

<template>
  <aside class="sidebar-wrap" :class="{ collapsed: isCollapsed }">
    <div class="user-box">
      <div class="avatar">
        <img v-if="displayAvatar" :src="displayAvatar" alt="avatar" />
        <span v-else>{{ displayName.slice(0, 1) }}</span>
      </div>
      <div v-if="!isCollapsed" class="meta">
        <div class="name">{{ displayName }}</div>
        <div class="badge">今日 0 篇</div>
      </div>
    </div>

    <nav class="menu-list">
      <button
        v-for="menu in menus"
        :key="menu.path"
        class="menu-item"
        :class="{ active: route.path.startsWith(menu.path) }"
        @click="go(menu.path)"
      >
        <span class="icon">{{ menu.icon }}</span>
        <span v-if="!isCollapsed" class="label">{{ menu.label }}</span>
      </button>
    </nav>

    <div class="bottom-action">
      <button class="menu-item" @click="themeStore.togglePanel">
        <span class="icon">🎨</span>
        <span v-if="!isCollapsed" class="label">外观</span>
      </button>
    </div>

    <ThemePanel />
  </aside>
</template>

<style scoped>
.sidebar-wrap {
  height: 100%;
  background: var(--bg-secondary);
  border-right: 1px solid var(--border);
  display: flex;
  flex-direction: column;
  padding-top: 56px;
  position: relative;
  font-size: 15px;
}

.user-box {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 18px 14px;
}

.avatar {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  background: var(--bg-tertiary);
  display: grid;
  place-items: center;
  overflow: hidden;
}

.avatar img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.name {
  font-weight: 600;
  font-size: 16px;
  line-height: 1.35;
}

.badge {
  font-size: 14px;
  line-height: 1.45;
  color: var(--text-secondary);
}

.menu-list {
  display: flex;
  flex-direction: column;
  gap: 6px;
  padding: 6px;
}

.menu-item {
  width: 100%;
  height: 44px;
  border: 0;
  background: transparent;
  color: var(--text-secondary);
  border-radius: var(--radius-md);
  display: flex;
  align-items: center;
  gap: 12px;
  cursor: pointer;
  padding: 0 14px;
  font-size: 15px;
  line-height: 1.35;
}

.icon {
  font-size: 18px;
  width: 22px;
  text-align: center;
}

.menu-item.active {
  color: var(--text-primary);
  background: var(--accent-dim);
  box-shadow: inset 3px 0 0 var(--accent);
}

.menu-item:hover {
  background: var(--bg-tertiary);
}

.bottom-action {
  margin-top: auto;
  padding: 10px 6px;
}

.collapsed .label,
.collapsed .meta {
  display: none;
}

.collapsed .menu-item {
  justify-content: center;
  padding: 0;
}
</style>
