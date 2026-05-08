<script setup>
import { getCategoryTree } from '@/api/category'
import { getLinkedNotes, getNoteDetail } from '@/api/note'
import GraphMinimap from '@/components/graph/GraphMinimap.vue'
import KnowledgeGraph from '@/components/graph/KnowledgeGraph.vue'

const router = useRouter()

const graphRef = ref(null)
const keyword = ref('')
const selectedCategoryValue = ref('all')
const categoryOptions = ref([{ value: 'all', id: null, name: '全部分类' }])
const graphCategoryIds = ref(null)
const selectedNode = ref(null)
const selectedDetail = ref(null)
const linkedNotes = ref({ outgoing: [], incoming: [] })
const viewport = ref({ width: 1, height: 1, transform: { x: 0, y: 0, k: 1 }, nodes: [], edges: [] })

const selectedCategoryIds = computed(() =>
  selectedCategoryValue.value === 'all' ? [] : [Number(selectedCategoryValue.value)],
)
const visibleCategoryOptions = computed(() => {
  if (!graphCategoryIds.value) {
    return categoryOptions.value
  }
  const options = categoryOptions.value.filter((item) => item.value === 'all' || graphCategoryIds.value.has(item.id))
  if (graphCategoryIds.value.has(0) && !options.some((item) => item.id === 0)) {
    return [options[0], { value: '0', id: 0, name: '未分类' }, ...options.slice(1)]
  }
  return options
})
const categoryNameMap = computed(() => {
  const map = new Map()
  map.set(0, '未分类')
  categoryOptions.value.forEach((item) => {
    if (item.id != null) {
      map.set(item.id, item.name.trim())
    }
  })
  return map
})

const selectedCategoryName = computed(() => {
  const categoryId = selectedDetail.value?.categoryId ?? selectedNode.value?.categoryId ?? 0
  return selectedDetail.value?.categoryName || categoryNameMap.value.get(categoryId) || '未分类'
})

function flattenCategories(list = [], depth = 0) {
  return list.flatMap((item) => [
    { value: String(item.id), id: item.id, name: `${'　'.repeat(depth)}${item.name}` },
    ...flattenCategories(item.children || [], depth + 1),
  ])
}

async function loadCategories() {
  const response = await getCategoryTree()
  if (response.code === 200) {
    categoryOptions.value = [{ value: 'all', id: null, name: '全部分类' }, ...flattenCategories(response.data || [])]
  }
}

async function handleNodeClick(node) {
  selectedNode.value = node

  const [detailRes, linksRes] = await Promise.all([getNoteDetail(node.id), getLinkedNotes(node.id)])
  if (detailRes.code === 200) {
    selectedDetail.value = detailRes.data
  }
  if (linksRes.code === 200) {
    linkedNotes.value = linksRes.data || { outgoing: [], incoming: [] }
  }
}

function handleGraphLoaded(payload) {
  graphCategoryIds.value = new Set(payload.categories || [])
  if (selectedCategoryValue.value !== 'all' && !graphCategoryIds.value.has(Number(selectedCategoryValue.value))) {
    selectedCategoryValue.value = 'all'
  }
}

function handleViewportChange(payload) {
  viewport.value = payload
}

function resetView() {
  graphRef.value?.resetView()
}

function focusByKeyword() {
  graphRef.value?.focusByKeyword(keyword.value)
}

function goEdit() {
  if (!selectedNode.value?.id) {
    return
  }
  router.push(`/notes/${selectedNode.value.id}/edit`)
}

function exitGraph() {
  router.push('/home')
}

onMounted(loadCategories)
</script>

<template>
  <div class="graph-page">
    <button class="exit-btn" @click="exitGraph">退出图谱</button>

    <KnowledgeGraph
      ref="graphRef"
      :keyword="keyword"
      :active-category-ids="selectedCategoryIds"
      :highlight-node-id="selectedNode?.id"
      @node-click="handleNodeClick"
      @graph-loaded="handleGraphLoaded"
      @viewport-change="handleViewportChange"
    />

    <section class="control-panel">
      <div class="search-row">
        <input v-model="keyword" class="search-input" placeholder="搜索节点标题" @keyup.enter="focusByKeyword" />
        <button class="x-btn" @click="focusByKeyword">定位</button>
        <button class="x-btn" @click="resetView">重置视图</button>
      </div>
      <div class="category-row">
        <label class="category-label" for="graph-category-select">分类筛选</label>
        <select id="graph-category-select" v-model="selectedCategoryValue" class="category-select">
          <option v-for="item in visibleCategoryOptions" :key="item.value" :value="item.value">{{ item.name }}</option>
        </select>
      </div>
    </section>

    <section class="minimap-panel">
      <GraphMinimap :nodes="viewport.nodes || []" :edges="viewport.edges || []" :viewport="viewport" />
    </section>

    <aside v-if="selectedNode" class="drawer">
      <header class="drawer-head">
        <h3>{{ selectedNode.title }}</h3>
        <button class="x-btn" @click="selectedNode = null">关闭</button>
      </header>

      <p class="summary">{{ selectedDetail?.summary || selectedDetail?.excerpt || '暂无摘要' }}</p>
      <p class="meta">分类：{{ selectedCategoryName }}</p>

      <div class="link-box">
        <h4>正向链接</h4>
        <p v-for="item in linkedNotes.outgoing || []" :key="item.id">{{ item.title }}</p>
        <p v-if="!(linkedNotes.outgoing || []).length" class="muted">暂无</p>
      </div>

      <div class="link-box">
        <h4>反向链接</h4>
        <p v-for="item in linkedNotes.incoming || []" :key="item.id">{{ item.title }}</p>
        <p v-if="!(linkedNotes.incoming || []).length" class="muted">暂无</p>
      </div>

      <button class="open-btn" @click="goEdit">打开笔记</button>
    </aside>
  </div>
</template>

<style scoped>
.graph-page {
  position: relative;
  width: 100%;
  height: 100vh;
  background: var(--bg-primary);
}

.control-panel {
  position: absolute;
  top: 20px;
  right: 24px;
  width: min(440px, calc(100vw - 420px));
  padding: 12px;
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  background: color-mix(in srgb, var(--bg-secondary) 88%, #000);
  backdrop-filter: blur(8px);
  z-index: 10;
}

.exit-btn {
  position: absolute;
  top: 20px;
  left: 24px;
  z-index: 10;
  height: 36px;
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: color-mix(in srgb, var(--bg-secondary) 88%, #000);
  color: var(--text-primary);
  padding: 0 14px;
  cursor: pointer;
  backdrop-filter: blur(8px);
}

.search-row {
  display: grid;
  grid-template-columns: 1fr auto auto;
  gap: 8px;
}

.search-input {
  height: 34px;
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-card);
  color: var(--text-primary);
  padding: 0 10px;
}

.x-btn {
  height: 34px;
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-card);
  color: var(--text-primary);
  padding: 0 10px;
  cursor: pointer;
}

.category-row {
  margin-top: 10px;
  display: grid;
  grid-template-columns: auto 1fr;
  align-items: center;
  gap: 8px;
}

.category-label {
  color: var(--text-secondary);
  font-size: 13px;
}

.category-select {
  min-width: 0;
  height: 34px;
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-card);
  color: var(--text-primary);
  padding: 0 10px;
}

.minimap-panel {
  position: absolute;
  right: 24px;
  bottom: 20px;
  z-index: 10;
}

.drawer {
  position: absolute;
  top: 0;
  right: 0;
  width: 320px;
  height: 100%;
  border-left: 1px solid var(--border);
  background: color-mix(in srgb, var(--bg-secondary) 90%, #000);
  z-index: 11;
  padding: 16px;
  overflow-y: auto;
}

.drawer-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
}

.summary {
  color: var(--text-secondary);
  font-size: 14px;
  line-height: 1.7;
}

.meta {
  margin-top: 10px;
  color: var(--text-muted);
  font-size: 13px;
}

.link-box {
  margin-top: 14px;
  display: grid;
  gap: 6px;
}

.link-box h4 {
  color: var(--text-primary);
}

.link-box p {
  color: var(--text-secondary);
}

.muted {
  color: var(--text-muted);
}

.open-btn {
  width: 100%;
  margin-top: 18px;
  height: 36px;
  border: 0;
  border-radius: var(--radius-md);
  background: var(--accent);
  color: #fff;
  cursor: pointer;
}

@media (max-width: 1024px) {
  .drawer {
    width: 280px;
  }

  .control-panel {
    width: min(430px, calc(100vw - 310px));
  }
}

@media (max-width: 860px) {
  .drawer {
    display: none;
  }

  .control-panel {
    width: calc(100vw - 40px);
  }
}
</style>
