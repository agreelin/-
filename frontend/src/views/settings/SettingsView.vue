<script setup>
const menus = [
  { path: '/settings/profile', name: '个人信息' },
  { path: '/settings/appearance', name: '外观设置' },
  { path: '/settings/ai', name: 'AI 配置' },
  { path: '/settings/backup', name: '备份管理' },
]
</script>

<template>
  <div class="settings-wrap">
    <aside class="menu-card">
      <RouterLink v-for="item in menus" :key="item.path" :to="item.path" class="menu-link">
        {{ item.name }}
      </RouterLink>
    </aside>
    <section class="content-card">
      <RouterView />
    </section>
  </div>
</template>

<style scoped>
.settings-wrap {
  display: grid;
  grid-template-columns: 220px 1fr;
  gap: 16px;
}

.menu-card,
.content-card {
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  padding: 16px;
}

.menu-card {
  display: grid;
  gap: 8px;
  align-content: start;
}

.menu-link {
  color: var(--text-secondary);
  padding: 10px 12px;
  border-radius: var(--radius-md);
}

.menu-link.router-link-active {
  color: var(--text-primary);
  background: var(--accent-dim);
}
</style>
