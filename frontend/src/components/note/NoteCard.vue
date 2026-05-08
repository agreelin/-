<script setup>
const props = defineProps({
  note: {
    type: Object,
    required: true,
  },
  active: {
    type: Boolean,
    default: false,
  },
})

const emit = defineEmits(['select'])
</script>

<template>
  <article class="note-card" :class="{ active }" @click="emit('select', props.note)">
    <h4 class="title">{{ note.title || '无标题' }}</h4>
    <p class="summary">{{ note.summary || '暂无摘要' }}</p>
    <div class="meta">
      <span>字数 {{ note.wordCount ?? 0 }}</span>
      <span>{{ note.updateTime || '--' }}</span>
    </div>
  </article>
</template>

<style scoped>
.note-card {
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  padding: 12px;
  display: grid;
  gap: 6px;
  cursor: pointer;
}

.note-card.active {
  background: var(--accent-dim);
}

.title {
  font-size: 16px;
  color: var(--text-primary);
}

.summary {
  color: var(--text-secondary);
  font-size: 13px;
}

.meta {
  display: flex;
  justify-content: space-between;
  color: var(--text-muted);
  font-size: 12px;
}
</style>
