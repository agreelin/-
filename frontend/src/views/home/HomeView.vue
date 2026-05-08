<script setup>
import { getOverview, getHeatmap, getTrend } from '@/api/statistics'
import { getRecentNotes } from '@/api/note'
import OverviewCards from '@/components/stats/OverviewCards.vue'
import LoginHeatmap from '@/components/stats/LoginHeatmap.vue'
import TrendChart from '@/components/stats/TrendChart.vue'
import NoteCard from '@/components/note/NoteCard.vue'
import { useRouter } from 'vue-router'

const router = useRouter()

const currentYear = new Date().getFullYear()
const selectedYear = ref(currentYear)

const overview = ref({})
const heatmapData = ref([])
const trendData = ref([])
const recentNotes = ref([])
const loading = ref(false)

async function loadHomeData() {
  loading.value = true
  try {
    const [overviewRes, heatmapRes, trendRes, recentRes] = await Promise.allSettled([
      getOverview(),
      getHeatmap(selectedYear.value),
      getTrend(30),
      getRecentNotes(),
    ])

    if (overviewRes.status === 'fulfilled' && overviewRes.value.code === 200) {
      overview.value = overviewRes.value.data || {}
    }
    if (heatmapRes.status === 'fulfilled' && heatmapRes.value.code === 200) {
      heatmapData.value = heatmapRes.value.data?.data || []
    }
    if (trendRes.status === 'fulfilled' && trendRes.value.code === 200) {
      trendData.value = trendRes.value.data || []
    }
    if (!trendData.value.length && Array.isArray(overview.value?.recentTrend)) {
      trendData.value = overview.value.recentTrend
    }
    if (recentRes.status === 'fulfilled' && recentRes.value.code === 200) {
      recentNotes.value = recentRes.value.data || []
    }
  } finally {
    loading.value = false
  }
}

watch(selectedYear, () => {
  getHeatmap(selectedYear.value).then((res) => {
    if (res.code === 200) {
      heatmapData.value = res.data?.data || []
    }
  })
})

function openRecentNoteEditor(note) {
  if (!note?.id) {
    return
  }
  router.push(`/notes/${note.id}/edit`)
}

onMounted(loadHomeData)
</script>

<template>
  <div class="home-view" :class="{ loading }">
    <section class="welcome-card">
      <div>
        <h2 class="welcome-title">你好，学习者 👋</h2>
        <p class="welcome-subtitle">今天又是充实的一天，继续加油！</p>
      </div>
      <div class="ai-card">
        <div class="ai-dot">✨</div>
        <div>
          <div class="ai-title">AI 写作助手 <span>BETA</span></div>
          <p>需要灵感时，随时调用 AI 帮你继续写作。</p>
        </div>
      </div>
    </section>

    <OverviewCards :stats="overview" />

    <section class="middle-grid">
      <div class="recent-card page-card">
        <h3>最近编辑</h3>
        <div class="recent-list">
          <NoteCard v-for="note in recentNotes.slice(0, 5)" :key="note.id" :note="note" @select="openRecentNoteEditor" />
          <p v-if="recentNotes.length === 0" class="empty-tip">暂无最近笔记</p>
        </div>
      </div>

      <div class="quick-card page-card">
        <h3>快速开始</h3>
        <button class="quick-item" @click="$router.push('/notes/new')">📝 新建笔记 <span>→</span></button>
        <button class="quick-item" @click="$router.push('/graph')">🕸️ 打开图谱 <span>→</span></button>
        <button class="quick-item" @click="$router.push('/settings/backup')">📦 导出备份 <span>→</span></button>
        <h3 class="trend-title">近期趋势</h3>
        <TrendChart :data="trendData" />
      </div>
    </section>

    <section class="heatmap-section page-card">
      <div class="heatmap-head">
        <h3>学习足迹 · {{ selectedYear }}年</h3>
        <select v-model="selectedYear" class="year-select">
          <option :value="currentYear">{{ currentYear }}</option>
          <option :value="currentYear - 1">{{ currentYear - 1 }}</option>
          <option :value="currentYear - 2">{{ currentYear - 2 }}</option>
        </select>
      </div>
      <LoginHeatmap :year="selectedYear" :data="heatmapData" />
    </section>
  </div>
</template>

<style scoped>
.home-view {
  display: grid;
  gap: 16px;
  padding: 4px;
}

.welcome-card {
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  padding: 18px;
  display: flex;
  justify-content: space-between;
  gap: 20px;
  align-items: center;
}

.welcome-title {
  font-size: 26px;
}

.welcome-subtitle {
  margin-top: 6px;
  color: var(--text-secondary);
}

.ai-card {
  min-width: 280px;
  display: flex;
  gap: 12px;
  align-items: center;
  background: var(--accent-dim);
  border-left: 4px solid var(--accent);
  border-radius: var(--radius-md);
  padding: 12px;
}

.ai-dot {
  animation: rotate-slow 8s linear infinite;
}

.ai-title {
  font-weight: 700;
}

.ai-title span {
  margin-left: 4px;
  font-size: 11px;
  background: var(--accent);
  color: #fff;
  border-radius: 99px;
  padding: 1px 6px;
}

.ai-card p {
  margin-top: 4px;
  color: var(--text-secondary);
  font-size: 12px;
}

.middle-grid {
  display: grid;
  grid-template-columns: 3fr 2fr;
  gap: 16px;
}

.recent-list {
  display: grid;
  gap: 10px;
}

.recent-card {
  gap: 12px;
  font-size: 15px;
}

.recent-card h3 {
  font-size: 20px;
  line-height: 1.35;
}

.recent-card :deep(.note-card) {
  padding: 14px 16px;
  gap: 8px;
}

.recent-card :deep(.title) {
  font-size: 17px;
  line-height: 1.35;
}

.recent-card :deep(.summary) {
  font-size: 15px;
  line-height: 1.55;
}

.recent-card :deep(.meta) {
  font-size: 14px;
  line-height: 1.45;
}

.quick-card {
  display: grid;
  gap: 10px;
}

.quick-item {
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-tertiary);
  color: var(--text-primary);
  display: flex;
  justify-content: space-between;
  align-items: center;
  height: 42px;
  padding: 0 12px;
  cursor: pointer;
}

.quick-item:hover {
  border-color: var(--accent-light);
}

.trend-title {
  margin-top: 6px;
}

.heatmap-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}

.year-select {
  border: 1px solid var(--border);
  background: var(--bg-tertiary);
  color: var(--text-primary);
  border-radius: var(--radius-md);
  height: 34px;
  padding: 0 10px;
}

.empty-tip {
  color: var(--text-muted);
  font-size: 15px;
  line-height: 1.6;
}

@media (max-width: 980px) {
  .welcome-card,
  .middle-grid {
    grid-template-columns: 1fr;
    display: grid;
  }

  .ai-card {
    min-width: 0;
  }
}
</style>
