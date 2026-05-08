<script setup>
import { getAdminUsers, updateAdminUserStatus } from '@/api/admin'

const loading = ref(false)
const message = ref('')
const query = reactive({ keyword: '', status: '', pageNum: 1, pageSize: 10 })
const page = ref({ records: [], total: 0, pages: 0, current: 1 })

async function loadUsers() {
  loading.value = true
  try {
    const params = { ...query, status: query.status === '' ? undefined : Number(query.status) }
    const response = await getAdminUsers(params)
    if (response.code === 200) page.value = response.data || { records: [] }
  } finally {
    loading.value = false
  }
}

async function toggleStatus(user) {
  const nextStatus = user.status === 1 ? 0 : 1
  await updateAdminUserStatus(user.id, nextStatus)
  message.value = `已${nextStatus === 1 ? '启用' : '禁用'}用户 ${user.username}`
  loadUsers()
}

function search() { query.pageNum = 1; loadUsers() }
function prevPage() { if (query.pageNum > 1) { query.pageNum -= 1; loadUsers() } }
function nextPage() { if (query.pageNum < page.value.pages) { query.pageNum += 1; loadUsers() } }

onMounted(loadUsers)
</script>

<template>
  <section class="admin-page">
    <header><h2>用户管理</h2></header>
    <div class="toolbar">
      <input v-model="query.keyword" placeholder="搜索用户名/邮箱/昵称" @keydown.enter.prevent="search" />
      <select v-model="query.status">
        <option value="">全部状态</option>
        <option value="1">启用</option>
        <option value="0">禁用</option>
      </select>
      <button @click="search">查询</button>
    </div>
    <table>
      <thead><tr><th>ID</th><th>用户名</th><th>邮箱</th><th>昵称</th><th>状态</th><th>注册时间</th><th>日志数</th><th>操作</th></tr></thead>
      <tbody>
        <tr v-for="user in page.records" :key="user.id">
          <td>{{ user.id }}</td><td>{{ user.username }}</td><td>{{ user.email || '-' }}</td><td>{{ user.nickname || '-' }}</td>
          <td><span :class="['status', user.status === 1 ? 'on' : 'off']">{{ user.status === 1 ? '启用' : '禁用' }}</span></td>
          <td>{{ user.createTime || '-' }}</td><td>{{ user.operationLogCount || 0 }}</td>
          <td><button class="link" @click="toggleStatus(user)">{{ user.status === 1 ? '禁用' : '启用' }}</button></td>
        </tr>
      </tbody>
    </table>
    <footer><button :disabled="query.pageNum <= 1" @click="prevPage">上一页</button><span>{{ page.current || query.pageNum }} / {{ page.pages || 1 }}，共 {{ page.total || 0 }}</span><button :disabled="query.pageNum >= page.pages" @click="nextPage">下一页</button></footer>
    <p v-if="loading || message" class="muted">{{ loading ? '加载中...' : message }}</p>
  </section>
</template>

<style scoped>
.admin-page { display: grid; gap: 16px; }
h2 { font-size: 26px; }
.toolbar { display: grid; grid-template-columns: 1fr 140px auto; gap: 10px; }
input, select, button { height: 36px; border-radius: 10px; border: 1px solid rgba(255,255,255,.12); background: #151b2b; color: #f6f7fb; padding: 0 10px; }
button { background: #e8834a; border: 0; cursor: pointer; }
button:disabled { opacity: .5; cursor: not-allowed; }
table { width: 100%; border-collapse: collapse; background: #151b2b; border-radius: 14px; overflow: hidden; }
th, td { text-align: left; padding: 13px 14px; border-bottom: 1px solid rgba(255,255,255,.07); font-size: 15px; line-height: 1.45; }
th { color: #aeb7ca; }
.status { padding: 4px 10px; border-radius: 999px; font-size: 14px; }
.on { background: rgba(54, 211, 153, .14); color: #36d399; }
.off { background: rgba(255, 107, 107, .14); color: #ff9a9a; }
.link { height: 32px; padding: 0 12px; }
footer { display: flex; gap: 12px; align-items: center; justify-content: flex-end; color: #aeb7ca; font-size: 15px; }
.muted { color: #aeb7ca; }
</style>
