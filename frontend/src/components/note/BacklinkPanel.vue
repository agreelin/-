<script setup>
defineProps({
  list: {
    type: Array,
    default: () => [],
  },
})

const expanded = ref(false)
</script>

<template>
  <section class="backlink-panel">
    <button class="panel-head" @click="expanded = !expanded">
      <span>引用此笔记的（{{ list.length }}）</span>
      <span>{{ expanded ? '▾' : '▸' }}</span>
    </button>

    <div v-if="expanded" class="panel-body">
      <RouterLink v-for="item in list" :key="item.id" class="link-item" :to="`/notes/${item.id}`">
        {{ item.title }}
      </RouterLink>
      <p v-if="list.length === 0" class="empty">暂无反向链接</p>
    </div>
  </section>
</template>

<style scoped>
.backlink-panel {
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-card);
}

.panel-head {
  width: 100%;
  height: 38px;
  border: 0;
  background: transparent;
  color: var(--text-primary);
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 0 10px;
  cursor: pointer;
}

.panel-body {
  border-top: 1px solid var(--border);
  padding: 8px;
  display: grid;
  gap: 6px;
}

.link-item {
  color: var(--text-secondary);
  padding: 6px 8px;
  border-radius: var(--radius-sm);
}

.link-item:hover {
  background: var(--bg-tertiary);
  color: var(--text-primary);
}

.empty {
  color: var(--text-muted);
}
</style>
