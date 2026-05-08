<script setup>
import { getAdminOverview } from '@/api/admin'

const loading = ref(false)
const overview = ref({})

const cards = computed(() => [
  { label: '注册用户', value: overview.value.totalUsers || 0 },
  { label: '启用用户', value: overview.value.enabledUsers || 0 },
  { label: '禁用用户', value: overview.value.disabledUsers || 0 },
  { label: '今日注册', value: overview.value.todayRegisteredUsers || 0 },
  { label: '操作日志', value: overview.value.totalOperationLogs || 0 },
  { label: '今日日志', value: overview.value.todayOperationLogs || 0 },
])

async function loadOverview() {
  loading.value = true
  try {
    const response = await getAdminOverview()
    if (response.code === 200) overview.value = response.data || {}
  } finally {
    loading.value = false
  }
}

onMounted(loadOverview)
</script>

<template>
  <section class="admin-page">
    <header>
      <h2>管理概览</h2>
      <button @click="loadOverview">刷新</button>
    </header>
    <div class="cards">
      <article v-for="card in cards" :key="card.label" class="card">
        <span>{{ card.label }}</span>
        <strong>{{ card.value }}</strong>
      </article>
    </div>
    <p v-if="loading" class="muted">加载中...</p>
  </section>
</template>

<style scoped>
.admin-page { display: grid; gap: 20px; }
header { display: flex; justify-content: space-between; align-items: center; }
h2 { font-size: 26px; }
button { height: 36px; border: 0; border-radius: 10px; padding: 0 14px; background: #e8834a; color: white; cursor: pointer; }
.cards { display: grid; grid-template-columns: repeat(auto-fit, minmax(180px, 1fr)); gap: 16px; }
.card { padding: 18px; border-radius: 16px; background: #151b2b; border: 1px solid rgba(255,255,255,.08); display: grid; gap: 10px; }
.card span { color: #aeb7ca; }
.card strong { font-size: 30px; }
.muted { color: #aeb7ca; }
</style>
