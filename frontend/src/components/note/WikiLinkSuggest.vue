<script setup>
import { suggestNotes } from '@/api/note'
import { debounce } from '@/utils/debounce'

const props = defineProps({
  visible: {
    type: Boolean,
    default: false,
  },
  keyword: {
    type: String,
    default: '',
  },
  position: {
    type: Object,
    default: () => ({ top: 160, left: 120 }),
  },
})

const emit = defineEmits(['select', 'close'])

const items = ref([])
const activeIndex = ref(0)

const fetchSuggestions = debounce(async () => {
  if (!props.keyword?.trim()) {
    items.value = []
    return
  }
  try {
    const response = await suggestNotes(props.keyword, 8)
    if (response.code === 200) {
      items.value = response.data?.records || []
      activeIndex.value = 0
    }
  } catch {
    items.value = []
  }
}, 200)

watch(
  () => props.keyword,
  () => {
    fetchSuggestions()
  },
)

function onSelect(item) {
  emit('select', item)
}

function onKeydown(event) {
  if (!props.visible) {
    return
  }
  if (event.key === 'ArrowDown') {
    event.preventDefault()
    if (items.value.length > 0) {
      activeIndex.value = (activeIndex.value + 1) % items.value.length
    }
  } else if (event.key === 'ArrowUp') {
    event.preventDefault()
    if (items.value.length > 0) {
      activeIndex.value = (activeIndex.value - 1 + items.value.length) % items.value.length
    }
  } else if (event.key === 'Enter') {
    if (items.value[activeIndex.value]) {
      event.preventDefault()
      onSelect(items.value[activeIndex.value])
    }
  } else if (event.key === 'Escape') {
    emit('close')
  }
}

onMounted(() => {
  window.addEventListener('keydown', onKeydown)
})

onBeforeUnmount(() => {
  window.removeEventListener('keydown', onKeydown)
})
</script>

<template>
  <div v-if="visible" class="suggest" :style="{ top: `${position.top}px`, left: `${position.left}px` }">
    <button
      v-for="(item, index) in items"
      :key="item.id"
      class="suggest-item"
      :class="{ active: index === activeIndex }"
      @click="onSelect(item)"
    >
      <span class="title">{{ item.title }}</span>
      <span class="category">{{ item.categoryName || '未分类' }}</span>
    </button>
    <p v-if="items.length === 0" class="empty">暂无匹配笔记</p>
  </div>
</template>

<style scoped>
.suggest {
  position: fixed;
  width: 280px;
  max-height: 260px;
  overflow-y: auto;
  background: var(--bg-secondary);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow);
  z-index: 350;
  padding: 6px;
}

.suggest-item {
  width: 100%;
  border: 0;
  background: transparent;
  color: var(--text-primary);
  display: flex;
  justify-content: space-between;
  gap: 10px;
  align-items: center;
  height: 34px;
  border-radius: var(--radius-sm);
  padding: 0 8px;
  cursor: pointer;
}

.suggest-item.active,
.suggest-item:hover {
  background: var(--accent-dim);
}

.category {
  color: var(--text-muted);
  font-size: 12px;
}

.empty {
  color: var(--text-muted);
  padding: 10px;
}
</style>
