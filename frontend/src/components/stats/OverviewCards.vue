<script setup>
const props = defineProps({
  stats: {
    type: Object,
    default: () => ({}),
  },
})

const numberFormatter = new Intl.NumberFormat('zh-CN')

function toNumber(value) {
  const parsed = Number(value ?? 0)
  return Number.isFinite(parsed) ? parsed : 0
}

function formatNumber(value) {
  return numberFormatter.format(Math.round(toNumber(value)))
}

function percent(value, total) {
  const safeTotal = toNumber(total)
  if (!safeTotal) return 0
  return Math.round((toNumber(value) / safeTotal) * 100)
}

function clampProgress(value, max) {
  const safeMax = toNumber(max)
  if (!safeMax) return 8
  return Math.min(100, Math.max(8, Math.round((toNumber(value) / safeMax) * 100)))
}

const cardList = computed(() => {
  const stats = props.stats || {}
  const totalNotes = toNumber(stats.totalNotes)
  const totalLinks = toNumber(stats.totalLinks)
  const weekNewNotes = toNumber(stats.weekNewNotes)
  const monthNewNotes = toNumber(stats.monthNewNotes)
  const totalWords = toNumber(stats.totalWords)
  const activeDays = Array.isArray(stats.recentTrend)
    ? stats.recentTrend.filter((item) => toNumber(item.count) > 0).length
    : 0

  return [
    {
      key: 'totalNotes',
      label: '笔记总数',
      value: totalNotes,
      unit: '篇',
      icon: '📝',
      tone: 'orange',
      summary: `${formatNumber(stats.starredNotes)} 收藏 · ${formatNumber(stats.draftNotes)} 草稿`,
      metrics: [
        { label: '分类', value: formatNumber(stats.totalCategories) },
        { label: '标签', value: formatNumber(stats.totalTags) },
      ],
      progressLabel: `收藏占比 ${percent(stats.starredNotes, totalNotes)}%`,
      progress: clampProgress(stats.starredNotes, totalNotes),
    },
    {
      key: 'totalLinks',
      label: '知识链接数',
      value: totalLinks,
      unit: '条',
      icon: '🕸️',
      tone: 'blue',
      summary: `平均每篇 ${totalNotes ? (totalLinks / totalNotes).toFixed(1) : '0.0'} 条链接`,
      metrics: [
        { label: '高连接', value: formatNumber(stats.topConnectedNotes?.length) },
        { label: '链接密度', value: `${percent(totalLinks, Math.max(totalNotes, 1) * 2)}%` },
      ],
      progressLabel: '结构化程度',
      progress: clampProgress(totalLinks, Math.max(totalNotes, 1) * 2),
    },
    {
      key: 'weekNewNotes',
      label: '本周新增',
      value: weekNewNotes,
      unit: '篇',
      icon: '📈',
      tone: 'green',
      summary: `本月新增 ${formatNumber(monthNewNotes)} 篇`,
      metrics: [
        { label: '30日活跃', value: `${activeDays} 天` },
        { label: '周占月', value: `${percent(weekNewNotes, monthNewNotes)}%` },
      ],
      progressLabel: '本月贡献',
      progress: clampProgress(weekNewNotes, Math.max(monthNewNotes, 1)),
    },
    {
      key: 'totalWords',
      label: '总字数',
      value: totalWords,
      unit: '字',
      icon: '🔤',
      tone: 'purple',
      summary: `平均每篇 ${formatNumber(totalWords / Math.max(totalNotes, 1))} 字`,
      metrics: [
        { label: '千字量', value: `${formatNumber(totalWords / 1000)}k` },
        { label: '沉淀度', value: `${percent(totalWords, Math.max(totalNotes, 1) * 1200)}%` },
      ],
      progressLabel: '内容沉淀',
      progress: clampProgress(totalWords, Math.max(totalNotes, 1) * 1200),
    },
  ].map((card) => ({
    ...card,
    valueDisplay: formatNumber(card.value),
  }))
})
</script>

<template>
  <div class="overview-cards">
    <article v-for="card in cardList" :key="card.key" class="card-item" :data-tone="card.tone">
      <div class="icon-wrap">{{ card.icon }}</div>

      <div class="card-main">
        <div class="card-head">
          <span class="label">{{ card.label }}</span>
          <span class="unit">{{ card.unit }}</span>
        </div>
        <div class="value-row">
          <span class="value">{{ card.valueDisplay }}</span>
        </div>
        <p class="summary">{{ card.summary }}</p>
      </div>

      <div class="metric-row">
        <div v-for="metric in card.metrics" :key="metric.label" class="metric-pill">
          <span>{{ metric.label }}</span>
          <strong>{{ metric.value }}</strong>
        </div>
      </div>

      <div class="progress-wrap">
        <div class="progress-meta">
          <span>{{ card.progressLabel }}</span>
          <span>{{ card.progress }}%</span>
        </div>
        <div class="progress-track">
          <span :style="{ width: `${card.progress}%` }"></span>
        </div>
      </div>
    </article>
  </div>
</template>

<style scoped>
.overview-cards {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
}

.card-item {
  --tone-color: var(--accent);
  --tone-bg: var(--accent-dim);
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  padding: 16px;
  min-height: 178px;
  display: grid;
  grid-template-columns: 46px minmax(0, 1fr);
  grid-template-rows: auto auto auto;
  gap: 12px 14px;
  align-items: start;
  overflow: hidden;
  position: relative;
  transition: transform var(--transition-normal), box-shadow var(--transition-normal);
}

.card-item::before {
  content: '';
  position: absolute;
  inset: 0 0 auto;
  height: 3px;
  background: var(--tone-color);
  opacity: 0.85;
}

.card-item[data-tone='blue'] {
  --tone-color: #38bdf8;
  --tone-bg: rgba(56, 189, 248, 0.14);
}

.card-item[data-tone='green'] {
  --tone-color: #5daa6f;
  --tone-bg: rgba(93, 170, 111, 0.16);
}

.card-item[data-tone='purple'] {
  --tone-color: #a78bfa;
  --tone-bg: rgba(167, 139, 250, 0.14);
}

.card-item:hover {
  transform: translateY(-3px);
  box-shadow: 0 8px 28px rgba(0, 0, 0, 0.35);
}

.icon-wrap {
  width: 46px;
  height: 46px;
  border-radius: 999px;
  background: var(--tone-bg);
  display: grid;
  place-items: center;
  font-size: 20px;
}

.card-main {
  min-width: 0;
}

.card-head,
.value-row,
.progress-meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.value {
  font-size: 34px;
  line-height: 1.1;
  font-family: var(--font-display);
  color: var(--text-primary);
  min-width: 0;
  word-break: break-word;
}

.label {
  color: var(--text-secondary);
  font-size: 14px;
  line-height: 1.35;
  min-width: 0;
}

.unit {
  color: var(--text-muted);
  font-size: 12px;
  white-space: nowrap;
}

.summary {
  margin-top: 6px;
  color: var(--text-secondary);
  font-size: 13px;
  line-height: 1.45;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.metric-row {
  grid-column: 1 / -1;
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 8px;
}

.metric-pill {
  min-width: 0;
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-tertiary);
  padding: 8px 10px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  font-size: 12px;
  color: var(--text-muted);
}

.metric-pill span {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.metric-pill strong {
  color: var(--text-primary);
  font-size: 14px;
  font-weight: 700;
  white-space: nowrap;
}

.progress-wrap {
  grid-column: 1 / -1;
  display: grid;
  gap: 6px;
}

.progress-meta {
  color: var(--text-muted);
  font-size: 12px;
  line-height: 1.3;
}

.progress-track {
  height: 6px;
  border-radius: 999px;
  background: var(--bg-tertiary);
  overflow: hidden;
}

.progress-track span {
  display: block;
  height: 100%;
  border-radius: inherit;
  background: linear-gradient(90deg, var(--tone-color), var(--accent-light));
}

@media (max-width: 1100px) {
  .overview-cards {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 640px) {
  .overview-cards {
    grid-template-columns: 1fr;
  }
}
</style>
