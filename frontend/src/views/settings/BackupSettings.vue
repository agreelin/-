<script setup>
import { getBackupRecords, importBackup } from '@/api/backup'

const loading = ref(false)
const records = ref([])
const pickedFile = ref(null)
const dragOver = ref(false)
const importResult = ref(null)
const message = ref('')

async function downloadWithAuth(path, fallbackName) {
  const token = localStorage.getItem('xueji_token')
  const response = await fetch(path, {
    headers: token ? { Authorization: `Bearer ${token}` } : {},
  })
  if (!response.ok) {
    message.value = '下载失败，请稍后重试。'
    return
  }
  const blob = await response.blob()
  const disposition = response.headers.get('content-disposition') || ''
  const matched = disposition.match(/filename\*=UTF-8''([^;]+)|filename="?([^";]+)"?/i)
  const fileName = decodeURIComponent(matched?.[1] || matched?.[2] || fallbackName)
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = fileName
  link.click()
  URL.revokeObjectURL(url)
}

async function loadRecords() {
  const response = await getBackupRecords()
  if (response.code === 200) {
    records.value = response.data || []
  }
}

function selectFile(file) {
  if (!file) {
    return
  }
  if (!file.name.endsWith('.xueji')) {
    message.value = '仅支持 .xueji 备份文件。'
    return
  }
  pickedFile.value = file
  importResult.value = null
  message.value = ''
}

function onFileChange(event) {
  selectFile(event.target.files?.[0])
}

function onDrop(event) {
  event.preventDefault()
  dragOver.value = false
  selectFile(event.dataTransfer?.files?.[0])
}

async function confirmImport() {
  if (!pickedFile.value) {
    message.value = '请先选择备份文件。'
    return
  }
  loading.value = true
  try {
    const response = await importBackup(pickedFile.value)
    if (response.code === 200) {
      importResult.value = response.data || null
      message.value = '导入完成。'
      await loadRecords()
    } else {
      message.value = '导入失败，请重试。'
    }
  } finally {
    loading.value = false
  }
}

onMounted(loadRecords)
</script>

<template>
  <section class="backup-settings">
    <header>
      <h3>备份与导入</h3>
      <p>支持导出 `.xueji` 全量备份或 Markdown ZIP，支持拖拽导入。</p>
    </header>

    <div class="export-row">
      <button class="x-btn" @click="downloadWithAuth('/api/backup/export', 'xueji-backup.xueji')">导出全部备份（.xueji）</button>
      <button class="x-btn second" @click="downloadWithAuth('/api/backup/export/markdown', 'xueji-markdown.zip')">导出 Markdown ZIP</button>
    </div>

    <div
      class="drop-area"
      :class="{ active: dragOver }"
      @dragover.prevent="dragOver = true"
      @dragleave.prevent="dragOver = false"
      @drop="onDrop"
    >
      <p>拖拽 `.xueji` 文件到此处，或点击选择文件</p>
      <input type="file" accept=".xueji" @change="onFileChange" />
      <p v-if="pickedFile" class="file-name">已选择：{{ pickedFile.name }}（{{ Math.ceil(pickedFile.size / 1024) }} KB）</p>
      <button class="x-btn" :disabled="loading" @click="confirmImport">{{ loading ? '导入中...' : '确认导入' }}</button>
    </div>

    <p v-if="message" class="notice">{{ message }}</p>

    <div v-if="importResult" class="result-box">
      <h4>导入结果</h4>
      <p>导入笔记：{{ importResult.importedNotes || 0 }}</p>
      <p>导入分类：{{ importResult.importedCategories || 0 }}</p>
      <p>导入标签：{{ importResult.importedTags || 0 }}</p>
      <p>跳过笔记：{{ importResult.skippedNotes || 0 }}</p>
      <p>失败笔记：{{ importResult.failedNotes || 0 }}</p>
    </div>

    <section class="record-section">
      <h4>最近备份记录</h4>
      <table>
        <thead>
          <tr>
            <th>文件名</th>
            <th>大小</th>
            <th>笔记数</th>
            <th>创建时间</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="item in records.slice(0, 5)" :key="item.id">
            <td>{{ item.fileName || '--' }}</td>
            <td>{{ item.fileSize || '--' }}</td>
            <td>{{ item.noteCount || '--' }}</td>
            <td>{{ item.createTime || '--' }}</td>
          </tr>
        </tbody>
      </table>
    </section>
  </section>
</template>

<style scoped>
.backup-settings {
  display: grid;
  gap: 14px;
}

header p {
  color: var(--text-secondary);
  margin-top: 4px;
}

.export-row {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.x-btn {
  display: inline-grid;
  place-items: center;
  border: 0;
  border-radius: var(--radius-md);
  min-height: 36px;
  padding: 0 14px;
  background: var(--accent);
  color: #fff;
  cursor: pointer;
}

.x-btn.second {
  background: var(--bg-tertiary);
  color: var(--text-primary);
  border: 1px solid var(--border);
}

.x-btn:disabled {
  opacity: 0.65;
  cursor: not-allowed;
}

.drop-area {
  border: 1px dashed var(--border);
  border-radius: var(--radius-lg);
  background: var(--bg-secondary);
  padding: 14px;
  display: grid;
  gap: 8px;
  justify-items: start;
}

.drop-area.active {
  border-color: var(--accent);
  background: var(--accent-dim);
}

input[type='file'] {
  color: var(--text-secondary);
}

.file-name,
.notice {
  color: var(--accent-light);
}

.result-box {
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-secondary);
  padding: 12px;
  display: grid;
  gap: 6px;
}

.record-section {
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-secondary);
  padding: 12px;
}

table {
  width: 100%;
  border-collapse: collapse;
  margin-top: 8px;
}

th,
td {
  border-bottom: 1px solid var(--border);
  text-align: left;
  padding: 8px 6px;
  color: var(--text-secondary);
  font-size: 13px;
}

th {
  color: var(--text-primary);
}
</style>
