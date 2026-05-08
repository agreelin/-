<script setup>
const props = defineProps({
  node: {
    type: Object,
    required: true,
  },
  activeId: {
    type: Number,
    default: 0,
  },
  level: {
    type: Number,
    default: 0,
  },
  editingId: {
    type: Number,
    default: 0,
  },
  editingName: {
    type: String,
    default: '',
  },
})

const emit = defineEmits(['select', 'rename-name-change', 'rename-submit', 'rename-cancel'])

const expanded = ref(true)
const isEditing = computed(() => props.editingId === props.node.id)
const hasChildren = computed(() => (props.node.children?.length || 0) > 0)
const nodeIcon = computed(() => {
  if (props.node.icon) {
    return props.node.icon
  }
  if (!hasChildren.value) {
    return '📄'
  }
  return expanded.value ? '📂' : '📁'
})

function toggleExpand() {
  if (!hasChildren.value) {
    return
  }
  expanded.value = !expanded.value
}

function onSelect() {
  emit('select', props.node.id)
}

function onSubmitRename() {
  emit('rename-submit', props.node.id)
}
</script>

<template>
  <div class="category-node">
    <button class="row" :class="{ active: activeId === node.id }" :style="{ paddingLeft: `${10 + level * 14}px` }" @click="onSelect">
      <span class="arrow" @mousedown.stop.prevent @click.stop.prevent="toggleExpand">
        <span v-if="hasChildren">{{ expanded ? '▾' : '▸' }}</span>
      </span>
      <span class="name">
        <template v-if="isEditing">
          <input
            :value="editingName"
            class="rename-input"
            maxlength="50"
            @click.stop
            @input="emit('rename-name-change', $event.target.value)"
            @keydown.enter.prevent="onSubmitRename"
            @keydown.esc.prevent="emit('rename-cancel')"
            @blur="onSubmitRename"
          />
        </template>
        <template v-else>{{ nodeIcon }} {{ node.name }}</template>
      </span>
      <span class="count">{{ node.noteCount || 0 }}</span>
    </button>

    <div v-if="expanded && hasChildren" class="children">
      <CategoryItem
        v-for="child in node.children"
        :key="child.id"
        :node="child"
        :active-id="activeId"
        :level="level + 1"
        :editing-id="editingId"
        :editing-name="editingName"
        @select="emit('select', $event)"
        @rename-name-change="emit('rename-name-change', $event)"
        @rename-submit="emit('rename-submit', $event)"
        @rename-cancel="emit('rename-cancel')"
      />
    </div>
  </div>
</template>

<style scoped>
.row {
  width: 100%;
  border: 0;
  background: transparent;
  color: var(--text-secondary);
  display: grid;
  grid-template-columns: 16px 1fr auto;
  align-items: center;
  gap: 6px;
  height: 34px;
  border-radius: var(--radius-md);
  cursor: pointer;
  text-align: left;
  padding-right: 8px;
}

.row:hover {
  background: var(--bg-tertiary);
}

.row.active {
  color: var(--text-primary);
  background: var(--accent-dim);
}

.arrow {
  display: inline-grid;
  place-items: center;
  color: var(--text-muted);
  width: 12px;
  font-size: 12px;
}

.count {
  color: var(--text-muted);
  font-size: 12px;
}

.children {
  display: grid;
}

.name {
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.rename-input {
  width: 100%;
  max-width: 190px;
  height: 24px;
  border: 1px solid var(--accent);
  border-radius: 6px;
  background: var(--bg-card);
  color: var(--text-primary);
  padding: 0 6px;
}
</style>
