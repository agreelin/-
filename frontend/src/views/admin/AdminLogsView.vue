<script setup>
import { backupAdminOperationLogs, getAdminOperationLogs } from '@/api/admin'

const loading = ref(false)
const backingUp = ref(false)
const message = ref('')
const query = reactive({ keyword: '', module: '', operation: '', pageNum: 1, pageSize: 12 })
const page = ref({ records: [], total: 0, pages: 0, current: 1 })

async function loadLogs() {
  loading.value = true
  try {
    const response = await getAdminOperationLogs(query)
    if (response.code === 200) page.value = response.data || { records: [] }
  } finally {
    loading.value = false
  }
}

async function backupLogs() {
  backingUp.value = true
  try {
    const response = await backupAdminOperationLogs()
    message.value = response.code === 200 ? `备份成功：${response.data?.fileName || ''}` : response.message || '备份失败'
  } finally {
    backingUp.value = false
  }
}

function search() { query.pageNum = 1; loadLogs() }
function prevPage() { if (query.pageNum > 1) { query.pageNum -= 1; loadLogs() } }
function nextPage() { if (query.pageNum < page.value.pages) { query.pageNum += 1; loadLogs() } }

onMounted(loadLogs)
</script>

<template>
  <section class="admin-page">
    <header><h2>操作日志</h2><button :disabled="backingUp" @click="backupLogs">{{ backingUp ? '备份中...' : '备份全部日志' }}</button></header>
    <div class="toolbar">
      <input v-model="query.keyword" placeholder="搜索详情/模块/操作" @keydown.enter.prevent="search" />
      <input v-model="query.module" placeholder="模块" @keydown.enter.prevent="search" />
      <input v-model="query.operation" placeholder="操作" @keydown.enter.prevent="search" />
      <button @click="search">查询</button>
    </div>
    <table>
      <thead><tr><th>ID</th><th>用户</th><th>模块</th><th>操作</th><th>详情</th><th>时间</th></tr></thead>
      <tbody>
        <tr v-for="log in page.records" :key="log.id">
          <td>{{ log.id }}</td><td>{{ log.username || log.userId }}</td><td>{{ log.module }}</td><td>{{ log.operation }}</td><td>{{ log.detail || '-' }}</td><td>{{ log.createTime }}</td>
        </tr>
      </tbody>
    </table>
    <footer><button :disabled="query.pageNum <= 1" @click="prevPage">上一页</button><span>{{ page.current || query.pageNum }} / {{ page.pages || 1 }}，共 {{ page.total || 0 }}</span><button :disabled="query.pageNum >= page.pages" @click="nextPage">下一页</button></footer>
    <p v-if="loading || message" class="muted">{{ loading ? '加载中...' : message }}</p>
  </section>
</template>

<style scoped>
.admin-page { display: grid; gap: 16px; }
header { display: flex; justify-content: space-between; align-items: center; }
h2 { font-size: 26px; }
.toolbar { display: grid; grid-template-columns: 1fr 150px 150px auto; gap: 10px; }
input, button { height: 36px; border-radius: 10px; border: 1px solid rgba(255,255,255,.12); background: #151b2b; color: #f6f7fb; padding: 0 10px; }
button { background: #e8834a; border: 0; cursor: pointer; }
button:disabled { opacity: .5; cursor: not-allowed; }
table { width: 100%; border-collapse: collapse; background: #151b2b; border-radius: 14px; overflow: hidden; }
th, td { text-align: left; padding: 13px 14px; border-bottom: 1px solid rgba(255,255,255,.07); font-size: 15px; line-height: 1.45; vertical-align: top; }
th { color: #aeb7ca; }
footer { display: flex; gap: 12px; align-items: center; justify-content: flex-end; color: #aeb7ca; font-size: 15px; }
.muted { color: #aeb7ca; }
</style>
