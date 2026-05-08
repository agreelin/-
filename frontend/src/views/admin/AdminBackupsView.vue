<script setup>
import { getAdminBackupDownloadUrl, getAdminBackups } from '@/api/admin'

const loading = ref(false)
const backups = ref([])

async function loadBackups() {
  loading.value = true
  try {
    const response = await getAdminBackups()
    if (response.code === 200) backups.value = response.data || []
  } finally {
    loading.value = false
  }
}

function downloadBackup(id) {
  const token = localStorage.getItem('xueji_admin_token')
  fetch(getAdminBackupDownloadUrl(id), { headers: { Authorization: `Bearer ${token}` } })
    .then((response) => response.blob())
    .then((blob) => {
      const url = URL.createObjectURL(blob)
      const link = document.createElement('a')
      link.href = url
      link.download = `operation-logs-${id}.csv`
      link.click()
      URL.revokeObjectURL(url)
    })
}

onMounted(loadBackups)
</script>

<template>
  <section class="admin-page">
    <header><h2>日志备份</h2><button @click="loadBackups">刷新</button></header>
    <table>
      <thead><tr><th>ID</th><th>类型</th><th>文件名</th><th>大小</th><th>状态</th><th>创建时间</th><th>操作</th></tr></thead>
      <tbody>
        <tr v-for="item in backups" :key="item.id">
          <td>{{ item.id }}</td><td>{{ item.backupType }}</td><td>{{ item.fileName }}</td><td>{{ item.fileSize || 0 }} B</td><td>{{ item.status }}</td><td>{{ item.createTime }}</td>
          <td><button class="link" @click="downloadBackup(item.id)">下载</button></td>
        </tr>
      </tbody>
    </table>
    <p v-if="loading || !backups.length" class="muted">{{ loading ? '加载中...' : '暂无备份记录' }}</p>
  </section>
</template>

<style scoped>
.admin-page { display: grid; gap: 16px; }
header { display: flex; justify-content: space-between; align-items: center; }
h2 { font-size: 26px; }
button { height: 36px; border: 0; border-radius: 10px; padding: 0 12px; background: #e8834a; color: #fff; cursor: pointer; }
table { width: 100%; border-collapse: collapse; background: #151b2b; border-radius: 14px; overflow: hidden; }
th, td { text-align: left; padding: 13px 14px; border-bottom: 1px solid rgba(255,255,255,.07); font-size: 15px; line-height: 1.45; }
th { color: #aeb7ca; }
.link { height: 32px; }
.muted { color: #aeb7ca; }
</style>
