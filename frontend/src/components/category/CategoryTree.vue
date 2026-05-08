<script setup>
import CategoryItem from './CategoryItem.vue'

const props = defineProps({
  tree: {
    type: Array,
    default: () => [],
  },
  activeId: {
    type: Number,
    default: 0,
  },
  renameTargetId: {
    type: Number,
    default: 0,
  },
})

const emit = defineEmits(['select', 'add', 'rename', 'delete'])

const editingId = ref(0)
const editingName = ref('')

function findCategoryNodeById(list, id) {
  for (const node of list || []) {
    if (node.id === id) {
      return node
    }
    if (node.children?.length) {
      const target = findCategoryNodeById(node.children, id)
      if (target) {
        return target
      }
    }
  }
  return null
}

function startRenameById(id) {
  if (!id) {
    return
  }
  const target = findCategoryNodeById(props.tree, id)
  if (!target) {
    return
  }
  editingId.value = target.id
  editingName.value = target.name || ''
}

function startRename() {
  startRenameById(props.activeId)
}

function cancelRename() {
  editingId.value = 0
  editingName.value = ''
}

function submitRename(id) {
  const name = editingName.value.trim()
  if (!id || !name) {
    cancelRename()
    return
  }
  emit('rename', { id, name })
  cancelRename()
}

function onAdd() {
  emit('add', {
    parentId: props.activeId || null,
  })
}

function onTreeListClick(event) {
  const target = event.target
  if (target instanceof Element && target.closest('.row')) {
    return
  }
  emit('select', 0)
}

watch(
  () => props.activeId,
  (id) => {
    if (!id || (editingId.value && editingId.value !== id)) {
      cancelRename()
    }
  },
)

watch(
  () => props.renameTargetId,
  async (id) => {
    if (!id) {
      return
    }
    await nextTick()
    startRenameById(id)
  },
)
</script>

<template>
  <section class="tree-card">
    <header class="head">
      <h3>分类</h3>
      <div class="head-actions">
        <button class="action-btn" @click="onAdd">+ 新增</button>
        <button class="action-btn" :disabled="!activeId" @click="startRename">重命名</button>
        <button class="action-btn" :disabled="!activeId" @click="emit('delete', activeId)">删除</button>
      </div>
    </header>
    <div class="tree-list" @click="onTreeListClick">
      <CategoryItem
        v-for="node in tree"
        :key="node.id"
        :node="node"
        :active-id="activeId"
        :editing-id="editingId"
        :editing-name="editingName"
        @select="emit('select', $event)"
        @rename-name-change="editingName = $event"
        @rename-submit="submitRename"
        @rename-cancel="cancelRename"
      />
      <p v-if="tree.length === 0" class="empty">暂无分类</p>
    </div>
  </section>
</template>

<style scoped>
.tree-card {
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  height: 100%;
  display: flex;
  flex-direction: column;
}

.head {
  display: grid;
  gap: 8px;
  padding: 12px;
  border-bottom: 1px solid var(--border);
}

.head h3 {
  line-height: 1;
}

.head-actions {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 6px;
}

.action-btn {
  border: 1px solid var(--border);
  background: var(--bg-tertiary);
  color: var(--text-secondary);
  border-radius: var(--radius-md);
  height: 28px;
  padding: 0 6px;
  cursor: pointer;
  font-size: 12px;
}

.action-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.tree-list {
  flex: 1;
  min-height: 0;
  padding: 10px 6px;
  overflow-y: auto;
}

.empty {
  color: var(--text-muted);
  padding: 8px;
}
</style>
