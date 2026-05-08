<script setup>
import { getCategoryTree } from '@/api/category'
import { searchNotes } from '@/api/note'

const router = useRouter()
const route = useRoute()

const searchInputRef = ref(null)
const loading = ref(false)
const query = ref('')
const allResults = ref([])
const categoryOptions = ref([])

const filters = reactive({
  categoryId: null,
  tag: '',
  periodDays: 'all',
})

const categoryNameMap = computed(() => {
  const map = new Map()
  categoryOptions.value.forEach((item) => map.set(item.id, item.name))
  return map
})

function flattenCategories(list = [], depth = 0) {
  return list.flatMap((item) => [
    { id: item.id, name: `${'　'.repeat(depth)}${item.name}` },
    ...flattenCategories(item.children || [], depth + 1),
  ])
}

async function loadCategories() {
  const response = await getCategoryTree()
  if (response.code === 200) {
    categoryOptions.value = flattenCategories(response.data || [])
  }
}

function parseTags(value) {
  if (!value) {
    return []
  }
  if (Array.isArray(value)) {
    return value
  }
  return String(value)
    .split(',')
    .map((item) => item.trim())
    .filter(Boolean)
}

function normalizeResults(records = []) {
  return records.map((item) => ({
    ...item,
    tags: parseTags(item.tags),
  }))
}

async function runSearch() {
  if (!query.value.trim()) {
    allResults.value = []
    return
  }
  loading.value = true
  try {
    const response = await searchNotes(query.value.trim(), 1, 80)
    if (response.code === 200) {
      allResults.value = normalizeResults(response.data?.records || [])
    } else {
      allResults.value = []
    }
  } finally {
    loading.value = false
  }
}

function parseDate(value) {
  if (!value) {
    return 0
  }
  const timestamp = new Date(value).getTime()
  return Number.isNaN(timestamp) ? 0 : timestamp
}

const tagOptions = computed(() => {
  const set = new Set()
  allResults.value.forEach((item) => item.tags.forEach((tag) => set.add(tag)))
  return [...set]
})

const filteredResults = computed(() => {
  const now = Date.now()
  const periodLimit = filters.periodDays === 'all' ? null : now - Number(filters.periodDays) * 24 * 3600 * 1000

  return allResults.value.filter((item) => {
    const categoryMatch = filters.categoryId ? item.categoryId === filters.categoryId : true
    const tagMatch = filters.tag ? item.tags.includes(filters.tag) : true
    const timeMatch = periodLimit ? parseDate(item.updateTime || item.createTime) >= periodLimit : true
    return categoryMatch && tagMatch && timeMatch
  })
})

function escapeHtml(value = '') {
  return String(value)
    .replaceAll('&', '&amp;')
    .replaceAll('<', '&lt;')
    .replaceAll('>', '&gt;')
    .replaceAll('"', '&quot;')
    .replaceAll("'", '&#39;')
}

function highlightText(value) {
  const text = escapeHtml(value || '')
  const key = query.value.trim()
  if (!key) {
    return text
  }
  const escapedKey = key.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')
  return text.replace(new RegExp(escapedKey, 'gi'), (match) => `<mark>${match}</mark>`)
}

function resetFilters() {
  filters.categoryId = null
  filters.tag = ''
  filters.periodDays = 'all'
}

function handleEsc(event) {
  if (event.key === 'Escape') {
    router.back()
  }
}

onMounted(async () => {
  await loadCategories()

  const initialKeyword = typeof route.query.keyword === 'string' ? route.query.keyword : ''
  query.value = initialKeyword
  if (query.value) {
    await runSearch()
  }

  window.addEventListener('keydown', handleEsc)
  nextTick(() => searchInputRef.value?.focus())
})

onBeforeUnmount(() => {
  window.removeEventListener('keydown', handleEsc)
})
</script>

<template>
  <div class="search-page">
    <header class="search-head">
      <input
        ref="searchInputRef"
        v-model="query"
        class="search-input"
        placeholder="输入关键词全文搜索，按 Enter 开始"
        @keydown.enter.prevent="runSearch"
      />
      <button class="search-btn" :disabled="loading" @click="runSearch">{{ loading ? '搜索中...' : '搜索' }}</button>
    </header>

    <section class="search-body">
      <aside class="filter-side">
        <div class="filter-block">
          <h4>分类过滤</h4>
          <button class="chip" :class="{ active: filters.categoryId === null }" @click="filters.categoryId = null">全部</button>
          <button
            v-for="item in categoryOptions"
            :key="item.id"
            class="chip"
            :class="{ active: filters.categoryId === item.id }"
            @click="filters.categoryId = item.id"
          >
            {{ item.name }}
          </button>
        </div>

        <div class="filter-block">
          <h4>标签过滤</h4>
          <button class="chip" :class="{ active: filters.tag === '' }" @click="filters.tag = ''">全部</button>
          <button v-for="tag in tagOptions" :key="tag" class="chip" :class="{ active: filters.tag === tag }" @click="filters.tag = tag">
            #{{ tag }}
          </button>
        </div>

        <div class="filter-block">
          <h4>时间范围</h4>
          <select v-model="filters.periodDays" class="period-select">
            <option value="all">全部</option>
            <option value="7">最近 7 天</option>
            <option value="30">最近 30 天</option>
            <option value="90">最近 90 天</option>
          </select>
        </div>

        <button class="reset-btn" @click="resetFilters">重置筛选</button>
      </aside>

      <main class="result-main">
        <div class="result-head">
          <h3>搜索结果</h3>
          <span>{{ filteredResults.length }} 条</span>
        </div>

        <div v-if="filteredResults.length" class="result-list">
          <article v-for="item in filteredResults" :key="item.id" class="result-item">
            <RouterLink class="title" :to="`/notes/${item.id}`" v-html="highlightText(item.title || '无标题')" />
            <p class="excerpt" v-html="highlightText(item.summary || item.excerpt || item.content || '')" />
            <footer class="meta">
              <span>分类：{{ categoryNameMap.get(item.categoryId) || item.categoryName || '未分类' }}</span>
              <span>时间：{{ item.updateTime || item.createTime || '--' }}</span>
              <span class="tags">
                <em v-for="tag in item.tags" :key="`${item.id}-${tag}`">#{{ tag }}</em>
              </span>
            </footer>
          </article>
        </div>

        <div v-else class="empty-box">
          <h4>暂无搜索结果</h4>
          <p>请尝试修改关键词，或调整左侧过滤条件。</p>
        </div>
      </main>
    </section>
  </div>
</template>

<style scoped>
.search-page {
  height: calc(100vh - 112px);
  display: grid;
  grid-template-rows: auto 1fr;
  gap: 12px;
}

.search-head {
  display: grid;
  grid-template-columns: 1fr auto;
  gap: 8px;
}

.search-input {
  height: 48px;
  font-size: 20px;
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  background: var(--bg-card);
  color: var(--text-primary);
  padding: 0 14px;
}

.search-btn {
  height: 48px;
  min-width: 90px;
  border: 0;
  border-radius: var(--radius-lg);
  background: var(--accent);
  color: #fff;
  cursor: pointer;
}

.search-btn:disabled {
  opacity: 0.65;
  cursor: not-allowed;
}

.search-body {
  min-height: 0;
  display: grid;
  grid-template-columns: 240px minmax(0, 1fr);
  gap: 12px;
}

.filter-side {
  min-height: 0;
  overflow-y: auto;
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  padding: 12px;
  display: grid;
  gap: 14px;
  align-content: start;
}

.filter-block {
  display: grid;
  gap: 8px;
}

.filter-block h4 {
  color: var(--text-primary);
}

.chip {
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-tertiary);
  color: var(--text-secondary);
  text-align: left;
  height: 30px;
  padding: 0 10px;
  cursor: pointer;
}

.chip.active {
  background: var(--accent-dim);
  color: var(--accent);
}

.period-select,
.reset-btn {
  height: 34px;
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-tertiary);
  color: var(--text-primary);
  padding: 0 10px;
}

.reset-btn {
  cursor: pointer;
}

.result-main {
  min-height: 0;
  display: grid;
  grid-template-rows: auto 1fr;
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
}

.result-head {
  padding: 12px;
  border-bottom: 1px solid var(--border);
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.result-list {
  min-height: 0;
  overflow-y: auto;
  padding: 12px;
  display: grid;
  gap: 10px;
}

.result-item {
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-secondary);
  padding: 12px;
  display: grid;
  gap: 8px;
}

.title {
  color: var(--text-primary);
  font-size: 18px;
  font-weight: 700;
}

.excerpt {
  color: var(--text-secondary);
  line-height: 1.7;
}

.meta {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  color: var(--text-muted);
  font-size: 12px;
}

.tags {
  display: inline-flex;
  gap: 6px;
}

.tags em {
  font-style: normal;
  color: var(--accent-light);
}

.empty-box {
  min-height: 280px;
  display: grid;
  place-content: center;
  color: var(--text-muted);
  gap: 6px;
}

:deep(mark) {
  background: var(--accent-dim);
  color: var(--accent);
  border-radius: 4px;
  padding: 0 2px;
}

@media (max-width: 1000px) {
  .search-body {
    grid-template-columns: 1fr;
  }

  .filter-side {
    max-height: 240px;
  }
}
</style>

