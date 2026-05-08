<script setup>
import { summarizeWithContext } from '@/api/ai'
import { getCategoryTree } from '@/api/category'
import { addNote } from '@/api/note'
import { searchWeb } from '@/api/webSearch'

const router = useRouter()

const keyword = ref('')
const engine = ref('duckduckgo')
const resultLimit = ref(20)
const summaryContextLimit = 10
const loading = ref(false)
const summarizing = ref(false)
const saving = ref(false)

const results = ref([])
const summary = ref('')
const message = ref('')
const saveTitle = ref('')
const saveCategoryId = ref(0)
const categoryOptions = ref([{ id: 0, name: '未分类' }])

const engineOptions = [
  { label: 'DuckDuckGo', value: 'duckduckgo' },
  { label: 'Bing', value: 'bing' },
  { label: '百度', value: 'baidu' },
]

function countCjk(text = '') {
  return (String(text).match(/[\u4e00-\u9fff]/g) || []).length
}

function tryLatin1ToUtf8(text = '') {
  try {
    const source = String(text)
    const bytes = Uint8Array.from(Array.from(source, (char) => char.charCodeAt(0) & 0xff))
    return new TextDecoder('utf-8').decode(bytes)
  } catch {
    return text
  }
}

function normalizePossibleMojibake(text = '') {
  const source = String(text)
  const repaired = tryLatin1ToUtf8(source)
  return countCjk(repaired) > countCjk(source) ? repaired : source
}

function normalizeError(error, fallback = '请求失败，请稍后重试') {
  return error?.response?.data?.message || error?.message || fallback
}

function flattenCategories(list = [], depth = 0) {
  return list.flatMap((item) => [
    { id: item.id, name: `${'　'.repeat(depth)}${item.name}` },
    ...flattenCategories(item.children || [], depth + 1),
  ])
}

async function loadCategoryOptions() {
  try {
    const response = await getCategoryTree()
    if (response.code === 200) {
      categoryOptions.value = [{ id: 0, name: '未分类' }, ...flattenCategories(response.data || [])]
      return
    }
  } catch {}
  categoryOptions.value = [{ id: 0, name: '未分类' }]
}

function buildSummaryContext(items = results.value) {
  return items
    .map((item, index) => `${index + 1}. ${item.title}\n链接: ${item.url}\n摘要: ${item.snippet || '无'}\n`)
    .join('\n')
}

function buildCitationList(items = results.value.slice(0, summaryContextLimit)) {
  return items
    .map((item, index) => `${index + 1}. [${item.title}](${item.url})`)
    .join('\n')
}

function buildSavedNoteContent() {
  const summarySources = results.value.slice(0, summaryContextLimit)
  const browseOnlySources = results.value.slice(summaryContextLimit)
  const lines = []
  lines.push(`# 网页搜索总结：${keyword.value.trim() || '未命名关键词'}`)
  lines.push('')
  lines.push(`- 搜索引擎：${engine.value}`)
  lines.push(`- 结果条数：${results.value.length}`)
  lines.push(`- 生成时间：${new Date().toLocaleString()}`)
  lines.push('')
  lines.push('## AI总结')
  lines.push(summary.value.trim())
  lines.push('')
  lines.push('### 本节引用网址')
  lines.push(buildCitationList(summarySources) || '暂无')
  lines.push('')
  lines.push('## 总结使用来源')
  summarySources.forEach((item, index) => {
    lines.push(`${index + 1}. [${item.title}](${item.url})`)
  })
  if (browseOnlySources.length) {
    lines.push('')
    lines.push('## 额外浏览结果（未纳入AI总结上下文）')
    browseOnlySources.forEach((item, index) => {
      lines.push(`${index + 1}. [${item.title}](${item.url})`)
    })
  }
  return lines.join('\n')
}

async function runSearch() {
  const q = keyword.value.trim()
  message.value = ''
  if (!q) {
    results.value = []
    summary.value = ''
    return
  }

  loading.value = true
  summary.value = ''
  try {
    const response = await searchWeb({ keyword: q, engine: engine.value, limit: resultLimit.value })
    if (response.code === 200) {
      results.value = (response.data || []).map((item) => ({
        ...item,
        title: normalizePossibleMojibake(item.title || ''),
        snippet: normalizePossibleMojibake(item.snippet || ''),
      }))
      saveTitle.value = `搜索总结-${q}`
      if (!results.value.length) {
        message.value = '未获取到可用搜索结果，请尝试切换搜索引擎。'
      }
      return
    }
    results.value = []
    message.value = response.message || '搜索失败'
  } catch (error) {
    results.value = []
    message.value = normalizeError(error, '搜索失败，请稍后重试。')
  } finally {
    loading.value = false
  }
}

async function summarizeResults() {
  message.value = ''
  if (!results.value.length) {
    message.value = '请先获取搜索结果，再执行 AI 总结。'
    return
  }

  summarizing.value = true
  summary.value = ''

  const primaryPayload = {
    fullText: buildSummaryContext(results.value.slice(0, summaryContextLimit)).slice(0, 12000),
    instruction: `请仅基于前 ${summaryContextLimit} 条搜索结果做结构化总结，包含核心结论、关键事实、可执行建议，并在对应要点后标注来源序号或链接。`,
  }

  try {
    let response = await summarizeWithContext(primaryPayload, 90000)

    if ((!response?.data || !String(response.data).trim()) && results.value.length > 3) {
      const compactPayload = {
        fullText: buildSummaryContext(results.value.slice(0, 3)),
        instruction: '请用较短篇幅给出搜索结论和要点，并保留来源链接。',
      }
      response = await summarizeWithContext(compactPayload, 60000)
    }

    if (response.code === 200 && String(response.data || '').trim()) {
      summary.value = normalizePossibleMojibake(response.data)
      if (!saveTitle.value.trim()) {
        saveTitle.value = `搜索总结-${keyword.value.trim() || '未命名'}`
      }
      return
    }
    message.value = response.message || 'AI 总结未返回有效内容，请重试。'
  } catch (error) {
    const isTimeout = /timeout|ECONNABORTED/i.test(String(error?.message || ''))
    message.value = isTimeout
      ? 'AI 总结超时：已尝试延长等待并降级重试。建议减少结果条数后再试。'
      : normalizeError(error, 'AI 总结失败，请检查 AI 配置后重试。')
  } finally {
    summarizing.value = false
  }
}

async function saveSummaryAsNote() {
  message.value = ''
  if (!summary.value.trim()) {
    message.value = '暂无可保存的 AI 总结内容。'
    return
  }

  if (!window.confirm('是否一键保存当前搜索总结为新笔记？')) {
    return
  }

  saving.value = true
  try {
    const response = await addNote({
      title: saveTitle.value.trim() || `搜索总结-${new Date().toLocaleString()}`,
      content: buildSavedNoteContent(),
      categoryId: Number(saveCategoryId.value || 0),
      status: 1,
      isTop: 0,
      isStarred: 0,
      tagIds: [],
    })

    if (response.code === 200 && response.data) {
      if (window.confirm('已保存成功，是否立即跳转到该笔记编辑页？')) {
        router.push(`/notes/${response.data}/edit`)
      } else {
        message.value = '已保存为新笔记。'
      }
      return
    }
    message.value = response.message || '保存笔记失败'
  } catch (error) {
    message.value = normalizeError(error, '保存笔记失败，请稍后重试。')
  } finally {
    saving.value = false
  }
}

onMounted(loadCategoryOptions)
</script>

<template>
  <div class="web-search-page">
    <div class="head-card">
      <div class="search-row">
        <select v-model="engine" class="engine-select">
          <option v-for="item in engineOptions" :key="item.value" :value="item.value">{{ item.label }}</option>
        </select>
        <input v-model="keyword" class="keyword-input" placeholder="输入关键词进行网页搜索" @keydown.enter.prevent="runSearch" />
        <select v-model.number="resultLimit" class="limit-select">
          <option :value="5">5 条</option>
          <option :value="10">10 条</option>
          <option :value="20">20 条</option>
          <option :value="30">30 条</option>
          <option :value="50">50 条</option>
        </select>
        <button class="primary-btn" :disabled="loading" @click="runSearch">{{ loading ? '搜索中...' : '搜索' }}</button>
      </div>

      <div class="action-row">
        <div class="action-left">
          <button class="secondary-btn" :disabled="!results.length || summarizing" @click="summarizeResults">
            {{ summarizing ? 'AI 正在思考...' : 'AI 总结搜索结果' }}
          </button>
          <button class="secondary-btn" :disabled="!summary || saving" @click="saveSummaryAsNote">
            {{ saving ? '保存中...' : '一键保存为新笔记' }}
          </button>
        </div>
        <span class="result-count">共 {{ results.length }} 条结果，AI 总结仅使用前 {{ Math.min(results.length, summaryContextLimit) }} 条</span>
      </div>

      <div v-if="message" class="message">{{ message }}</div>
    </div>

    <div class="content-grid">
      <section class="result-panel">
        <h3>搜索结果</h3>
        <div v-if="results.length" class="result-list">
          <article v-for="(item, index) in results" :key="`${item.url}-${index}`" class="result-item">
            <a class="title" :href="item.url" target="_blank" rel="noopener noreferrer">{{ item.title }}</a>
            <p class="snippet">{{ item.snippet || '暂无摘要' }}</p>
            <div class="meta">
              <span>{{ item.engine }}</span>
              <a :href="item.url" target="_blank" rel="noopener noreferrer">{{ item.url }}</a>
            </div>
          </article>
        </div>
        <div v-else class="empty-box">暂无结果，请先搜索</div>
      </section>

      <section class="summary-panel">
        <h3>AI总结</h3>
        <input v-model="saveTitle" class="save-title-input" placeholder="保存为新笔记时的标题" />
        <select v-model.number="saveCategoryId" class="save-category-select">
          <option v-for="item in categoryOptions" :key="item.id" :value="item.id">{{ item.name }}</option>
        </select>
        <pre class="summary-content">{{ summary || (summarizing ? '正在生成总结，请稍候...' : '点击“AI 总结搜索结果”后显示内容') }}</pre>
      </section>
    </div>
  </div>
</template>

<style scoped>
.web-search-page { height: calc(100vh - 112px); display: grid; grid-template-rows: auto 1fr; gap: 12px; }
.head-card { background: var(--bg-card); border: 1px solid var(--border); border-radius: var(--radius-lg); padding: 12px; display: grid; gap: 10px; }
.search-row { display: grid; grid-template-columns: 160px 1fr 90px 90px; gap: 8px; }
.action-row { display: flex; align-items: center; justify-content: space-between; gap: 8px; }
.action-left { display: flex; gap: 8px; }
.message { border-radius: var(--radius-md); border: 1px solid var(--border); background: var(--bg-secondary); color: var(--text-secondary); padding: 8px 10px; font-size: 13px; }

.engine-select,
.keyword-input,
.limit-select,
.primary-btn,
.secondary-btn,
.save-title-input,
.save-category-select {
  height: 40px; border-radius: var(--radius-md); border: 1px solid var(--border);
  background: var(--bg-secondary); color: var(--text-primary); padding: 0 10px;
}

.keyword-input, .save-title-input { width: 100%; }
.primary-btn, .secondary-btn { cursor: pointer; }
.primary-btn { border: 0; background: var(--accent); color: #fff; }
.primary-btn:disabled, .secondary-btn:disabled { opacity: 0.65; cursor: not-allowed; }
.result-count { color: var(--text-muted); font-size: 13px; }

.content-grid { min-height: 0; display: grid; grid-template-columns: minmax(0, 1.5fr) minmax(0, 1fr); gap: 12px; }
.result-panel, .summary-panel {
  min-height: 0; background: var(--bg-card); border: 1px solid var(--border); border-radius: var(--radius-lg);
  padding: 12px; display: grid; grid-template-rows: auto 1fr; gap: 10px;
}
.summary-panel { grid-template-rows: auto auto 1fr; }
.result-list { min-height: 0; overflow-y: auto; display: grid; gap: 10px; }
.result-item { border: 1px solid var(--border); border-radius: var(--radius-md); background: var(--bg-secondary); padding: 10px; display: grid; gap: 6px; }
.title { color: var(--text-primary); font-weight: 700; }
.snippet { color: var(--text-secondary); line-height: 1.7; }
.meta { display: grid; gap: 4px; color: var(--text-muted); font-size: 12px; }
.meta a { color: var(--accent-light); word-break: break-all; }
.summary-content {
  min-height: 0; overflow-y: auto; white-space: pre-wrap; word-break: break-word;
  color: var(--text-secondary); line-height: 1.8; background: var(--bg-secondary);
  border: 1px solid var(--border); border-radius: var(--radius-md); padding: 10px;
}
.empty-box { min-height: 220px; display: grid; place-content: center; color: var(--text-muted); }

@media (max-width: 1100px) {
  .content-grid { grid-template-columns: 1fr; }
  .search-row { grid-template-columns: 1fr; }
  .action-row { flex-direction: column; align-items: flex-start; }
}
</style>
