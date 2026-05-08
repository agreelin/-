<script setup>
import { deleteNoteVersion, getNoteVersionDetail, getNoteVersions, restoreNoteVersion } from '@/api/note'

const props = defineProps({
  noteId: { type: [Number, String], default: 0 },
})

const emit = defineEmits(['restored'])

const loading = ref(false)
const versions = ref([])
const current = ref(null)
const message = ref('')

const changeTypeLabel = {
  UPDATE: '保存前快照',
  RESTORE_BACKUP: '恢复前备份',
}

async function loadVersions() {
  const id = Number(props.noteId || 0)
  if (!id) {
    versions.value = []
    current.value = null
    return
  }
  loading.value = true
  message.value = ''
  try {
    const response = await getNoteVersions(id)
    if (response.code === 200) {
      versions.value = response.data || []
      if (!versions.value.length) {
        current.value = null
      }
    } else {
      message.value = response.message || '加载历史版本失败'
    }
  } finally {
    loading.value = false
  }
}

async function selectVersion(version) {
  const response = await getNoteVersionDetail(props.noteId, version.id)
  if (response.code === 200) {
    current.value = response.data
    return
  }
  message.value = response.message || '加载版本详情失败'
}

async function onRestore() {
  if (!current.value || !window.confirm(`确认恢复到版本 v${current.value.versionNo}？当前内容会先自动备份。`)) {
    return
  }
  const response = await restoreNoteVersion(props.noteId, current.value.id)
  if (response.code === 200) {
    message.value = '已恢复历史版本'
    await loadVersions()
    emit('restored')
    return
  }
  message.value = response.message || '恢复历史版本失败'
}

async function onDeleteVersion() {
  if (!current.value || !window.confirm(`确认删除历史版本 v${current.value.versionNo}？该操作不可恢复。`)) {
    return
  }
  const deletedId = current.value.id
  const response = await deleteNoteVersion(props.noteId, deletedId)
  if (response.code === 200) {
    current.value = null
    await loadVersions()
    message.value = '已删除历史版本'
    return
  }
  message.value = response.message || '删除历史版本失败'
}

watch(() => props.noteId, loadVersions, { immediate: true })

defineExpose({ loadVersions })
</script>

<template>
  <section class="version-panel">
    <header class="panel-head">
      <h4>历史版本</h4>
      <button class="small-btn" :disabled="loading" @click="loadVersions">刷新</button>
    </header>

    <p v-if="message" class="message">{{ message }}</p>

    <div v-if="versions.length" class="version-list">
      <button
        v-for="item in versions"
        :key="item.id"
        class="version-item"
        :class="{ active: current?.id === item.id }"
        @click="selectVersion(item)"
      >
        <strong>v{{ item.versionNo }} · {{ changeTypeLabel[item.changeType] || item.changeType }}</strong>
        <span>{{ item.createTime }}</span>
        <span>{{ item.wordCount || 0 }} 字</span>
      </button>
    </div>
    <p v-else class="empty">暂无历史版本</p>

    <div v-if="current" class="version-detail">
      <div class="detail-head">
        <strong>{{ current.title }}</strong>
        <div class="detail-actions">
          <button class="small-btn primary" @click="onRestore">恢复此版本</button>
          <button class="small-btn danger" @click="onDeleteVersion">删除此版本</button>
        </div>
      </div>
      <pre>{{ current.content }}</pre>
    </div>
  </section>
</template>

<style scoped>
.version-panel {
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-card);
  padding: 10px;
  display: grid;
  gap: 8px;
}
.panel-head,
.detail-head { display: flex; justify-content: space-between; gap: 8px; align-items: center; }
.small-btn {
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  background: var(--bg-tertiary);
  color: var(--text-primary);
  height: 28px;
  padding: 0 8px;
  cursor: pointer;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  white-space: nowrap;
  line-height: 1;
}
.small-btn.primary { border: 0; background: var(--accent); color: #fff; }
.small-btn.danger { color: #ff8f8f; }
.small-btn:disabled { opacity: .5; cursor: not-allowed; }
.detail-actions { display: flex; gap: 6px; flex-shrink: 0; }
.version-list { display: grid; gap: 6px; max-height: 220px; overflow: auto; }
.version-item {
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  background: var(--bg-tertiary);
  color: var(--text-primary);
  padding: 8px;
  display: grid;
  gap: 3px;
  text-align: left;
  cursor: pointer;
}
.version-item.active { border-color: var(--accent); box-shadow: inset 3px 0 0 var(--accent); }
.version-item span,
.empty,
.message { color: var(--text-secondary); font-size: 12px; }
.version-detail { display: grid; gap: 8px; }
.version-detail pre {
  margin: 0;
  max-height: 260px;
  overflow: auto;
  white-space: pre-wrap;
  color: var(--text-secondary);
  background: var(--bg-tertiary);
  border-radius: var(--radius-sm);
  padding: 8px;
  font-family: var(--font-body);
}
</style>
