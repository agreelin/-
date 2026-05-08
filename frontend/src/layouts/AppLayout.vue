<script setup>
import { useUiStore } from '@/stores/ui'
import SideBar from '@/components/layout/SideBar.vue'
import TopBar from '@/components/layout/TopBar.vue'

const uiStore = useUiStore()
</script>

<template>
  <div class="app-layout">
    <SideBar class="sidebar" :class="{ collapsed: uiStore.sidebarCollapsed }" />
    <div class="main-area">
      <TopBar />
      <main class="content-area">
        <RouterView />
      </main>
    </div>
  </div>
</template>

<style scoped>
.app-layout {
  display: flex;
  min-height: 100vh;
  background: var(--bg-primary);
  color: var(--text-primary);
  font-family: var(--font-body);
}

.sidebar {
  width: 240px;
  flex-shrink: 0;
  transition: width var(--transition-slow);
}

.sidebar.collapsed {
  width: 64px;
}

.main-area {
  flex: 1;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.content-area {
  flex: 1;
  overflow-y: auto;
  padding: 24px;
  margin-top: 56px;
}
</style>
