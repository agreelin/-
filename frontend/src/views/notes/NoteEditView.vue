<script setup>
import { getCategoryTree } from '@/api/category'
import { addNote, getBacklinks, getNoteDetail, suggestNotes, updateNote, uploadNoteAsset } from '@/api/note'
import AiPanel from '@/components/ai/AiPanel.vue'
import BacklinkPanel from '@/components/note/BacklinkPanel.vue'
import NoteEditor from '@/components/note/NoteEditor.vue'
import NoteVersionPanel from '@/components/note/NoteVersionPanel.vue'
import WikiLinkSuggest from '@/components/note/WikiLinkSuggest.vue'
import { useAutoSave } from '@/composables/useAutoSave'
import { matchesAiShortcut, useKeyboard } from '@/composables/useKeyboard'
import { useAuthStore } from '@/stores/auth'
import { getSuggestKeyword, parseWikiLinks } from '@/utils/wikiLinkParser'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()

const noteId = ref(null)
const ready = ref(false)
const aiVisible = ref(false)
const selectedText = ref('')
const infoCollapsed = ref(false)
const categories = ref([])
const backlinks = ref([])
const tagInput = ref('')
const versionPanelRef = ref(null)

const form = reactive({
  title: '',
  content: '',
  categoryId: 0,
  tags: [],
  status: 0,
  isStarred: 0,
})
const saveMessage = ref('')
const assetUploading = ref(false)

const suggest = reactive({
  visible: false,
  keyword: '',
  position: { top: 140, left: 110 },
})

const forwardLinks = computed(() => parseWikiLinks(form.content))
const aiShortcutText = computed(() => authStore.userInfo?.aiShortcut || 'Ctrl+Space')
const words = computed(() => (form.content || '').replace(/\s/g, '').length)
const lines = computed(() => (form.content ? form.content.split(/\r?\n/).length : 0))
const readMinutes = computed(() => Math.max(1, Math.ceil(words.value / 300)))

const { saveStatus, triggerSave, saveImmediately } = useAutoSave(async () => {
  const content = form.content || ''
  if (!content.trim()) {
    throw new Error('内容不能为空')
  }

  const payload = {
    title: (form.title || '').trim() || '无标题',
    content,
    categoryId: Number(form.categoryId || 0),
    status: Number(form.status),
    isTop: 0,
    isStarred: Number(form.isStarred || 0),
    tagIds: [],
  }

  if (!noteId.value) {
    const res = await addNote(payload)
    if (res.code !== 200) {
      throw new Error('create failed')
    }

    const createdId =
      typeof res.data === 'number'
        ? res.data
        : Number(res.data?.id || res.data?.noteId || 0)

    if (!createdId) {
      throw new Error('create id missing')
    }

    noteId.value = createdId
    if (noteId.value) {
      router.replace(`/notes/${noteId.value}/edit`)
    }
  } else {
    const res = await updateNote(noteId.value, payload)
    if (res.code !== 200) {
      throw new Error('update failed')
    }
    versionPanelRef.value?.loadVersions?.()
  }
}, 3000)

async function onVersionRestored() {
  if (noteId.value) {
    ready.value = false
    await loadDetail(noteId.value)
    await nextTick()
    ready.value = true
    saveMessage.value = '已恢复历史版本'
  }
}

const saveText = computed(
  () =>
    ({
      saving: '保存中...',
      saved: '已保存',
      error: '保存失败',
    })[saveStatus.value] || '已保存',
)

function flatCategories(list = [], depth = 0) {
  return list.flatMap((item) => [
    { id: item.id, name: `${depth > 0 ? `${'└ '.repeat(depth)}` : ''}${item.name}` },
    ...flatCategories(item.children || [], depth + 1),
  ])
}

async function loadBase() {
  const c = await getCategoryTree()
  if (c.code === 200) {
    categories.value = flatCategories(c.data || [])
  }
}

function onCategoryFocus() {
  loadBase()
}

async function loadDetail(id) {
  if (!id) {
    return
  }
  const [d, b] = await Promise.all([getNoteDetail(id), getBacklinks(id)])
  if (d.code === 200) {
    const data = d.data || {}
    noteId.value = data.id
    form.title = data.title || ''
    form.content = data.content || ''
    form.categoryId = data.categoryId || 0
    form.tags = Array.isArray(data.tags)
      ? data.tags
      : typeof data.tags === 'string'
        ? data.tags.split(',').map((item) => item.trim()).filter(Boolean)
        : []
    form.status = typeof data.status === 'number' ? data.status : 0
    form.isStarred = typeof data.isStarred === 'number' ? data.isStarred : 0
  }
  if (b.code === 200) {
    backlinks.value = b.data || []
  }
}

function onEditorInput(value) {
  form.content = value
  const keyword = getSuggestKeyword(value)
  suggest.visible = value.endsWith('[[') || keyword !== ''
  suggest.keyword = keyword
}

function onEditorSelectionChange(value) {
  selectedText.value = value || ''
}

function appendAssetMarkdown(markdown) {
  if (!markdown) {
    return
  }
  const base = form.content || ''
  form.content = `${base}${base.endsWith('\n') || !base ? '' : '\n'}${markdown}\n`
}

async function onPasteFile(file) {
  if (!file || assetUploading.value) {
    return
  }
  assetUploading.value = true
  saveMessage.value = ''
  try {
    const response = await uploadNoteAsset(file, noteId.value)
    if (response.code === 200 && response.data?.markdown) {
      appendAssetMarkdown(response.data.markdown)
      saveMessage.value = `已插入附件：${file.name}`
      return
    }
    saveMessage.value = '附件上传失败，请重试'
  } catch {
    saveMessage.value = '附件上传失败，请重试'
  } finally {
    assetUploading.value = false
  }
}

function replaceFirstOccurrence(source, target, replacement) {
  const index = source.indexOf(target)
  if (index < 0) {
    return null
  }
  return `${source.slice(0, index)}${replacement}${source.slice(index + target.length)}`
}

function onAiReplaceContent(payload) {
  const nextContent = typeof payload === 'string' ? payload : payload?.content
  const mode = typeof payload === 'string' ? 'replace_all' : payload?.mode || 'replace_all'
  if (!nextContent?.trim()) {
    return
  }

  if (mode === 'append') {
    const confirmed = window.confirm('是否将 AI 返回内容追加到笔记末尾？')
    if (!confirmed) {
      return
    }
    form.content = `${form.content || ''}\n\n${nextContent}`.trim()
    selectedText.value = ''
    return
  }

  if (mode === 'replace_selection') {
    const selected = (selectedText.value || '').trim()
    if (!selected) {
      window.alert('当前没有选中文本，无法替换选中片段。')
      return
    }
    const confirmed = window.confirm('是否仅替换当前选中片段为 AI 返回内容？')
    if (!confirmed) {
      return
    }
    const replaced = replaceFirstOccurrence(form.content || '', selected, nextContent)
    if (replaced === null) {
      window.alert('未在当前内容中定位到选中文本，请重新选择后再试。')
      return
    }
    form.content = replaced
    selectedText.value = ''
    return
  }

  const confirmed = window.confirm('是否用 AI 返回内容全量替换当前笔记内容？')
  if (!confirmed) {
    return
  }
  form.content = nextContent
  selectedText.value = ''
}

function onSelectSuggest(item) {
  form.content = form.content.replace(/\[\[[^\]]{0,30}$/, `[[${item.title}]]`)
  suggest.visible = false
}

function parseNoteRoute(path = '') {
  const match = String(path).match(/^\/notes\/(\d+)(?:\/edit)?/)
  if (!match) {
    return null
  }
  return Number(match[1])
}

function focusAnchor(anchor = '') {
  const cleanAnchor = String(anchor || '').replace(/^#/, '').trim()
  if (!cleanAnchor) {
    return false
  }

  const decodedAnchor = decodeURIComponent(cleanAnchor)
  const previewRoot = document.querySelector('.md-editor-preview')
  if (!previewRoot) {
    return false
  }

  const candidates = [cleanAnchor, decodedAnchor]
  for (const id of candidates) {
    try {
      const selector = `#${CSS.escape(id)}`
      const target = previewRoot.querySelector(selector)
      if (!target) {
        continue
      }
      target.scrollIntoView({ behavior: 'smooth', block: 'center' })
      target.classList.add('anchor-focus')
      setTimeout(() => target.classList.remove('anchor-focus'), 1200)
      return true
    } catch {
      continue
    }
  }

  const normalizeSlug = (value) =>
    String(value || '')
      .trim()
      .toLowerCase()
      .replace(/<[^>]+>/g, '')
      .replace(/[\s_]+/g, '-')
      .replace(/-+/g, '-')
      .replace(/^-|-$/g, '')

  const targetSlug = normalizeSlug(decodedAnchor)
  if (targetSlug) {
    const headings = Array.from(previewRoot.querySelectorAll('h1, h2, h3, h4, h5, h6'))
    const heading = headings.find((item) => normalizeSlug(item.textContent || '') === targetSlug)
    if (heading) {
      heading.scrollIntoView({ behavior: 'smooth', block: 'center' })
      heading.classList.add('anchor-focus')
      setTimeout(() => heading.classList.remove('anchor-focus'), 1200)
      return true
    }
  }
  return false
}

async function openNoteByTitle(title = '') {
  const keyword = String(title || '').trim()
  if (!keyword) {
    return false
  }

  const response = await suggestNotes(keyword, 20)
  if (response.code !== 200) {
    return false
  }

  const records = response.data?.records || []
  const exact = records.find((item) => String(item.title || '').trim() === keyword)
  const target = exact || records[0]
  if (!target?.id) {
    return false
  }
  await router.push(`/notes/${target.id}/edit`)
  return true
}

async function onCtrlLinkClick(payload) {
  if (!payload) {
    return
  }

  if (payload.type === 'wiki') {
    const ok = await openNoteByTitle(payload.text)
    if (!ok) {
      saveMessage.value = `未找到笔记：${payload.text}`
    }
    return
  }

  const href = String(payload.href || '').trim()
  if (!href) {
    return
  }

  if (href.startsWith('#')) {
    const ok = focusAnchor(href)
    if (!ok) {
      saveMessage.value = `未定位到锚点：${href}`
    }
    return
  }

  const noteIdByPath = parseNoteRoute(href)
  if (noteIdByPath) {
    await router.push(`/notes/${noteIdByPath}/edit`)
    return
  }

  const wikiMatch = href.match(/^\[\[([^\]]+)\]\]$/)
  if (wikiMatch?.[1]) {
    const ok = await openNoteByTitle(wikiMatch[1].trim())
    if (!ok) {
      saveMessage.value = `未找到笔记：${wikiMatch[1].trim()}`
    }
    return
  }

  if (/^https?:\/\//i.test(href)) {
    window.open(href, '_blank', 'noopener,noreferrer')
  }
}

async function saveNow() {
  if (!form.content?.trim()) {
    saveMessage.value = '请先输入笔记内容再保存。'
    return
  }
  saveMessage.value = ''
  await saveImmediately()
}

function addTag() {
  const value = tagInput.value.trim()
  if (!value || form.tags.includes(value)) {
    tagInput.value = ''
    return
  }
  form.tags.push(value)
  tagInput.value = ''
}

function removeTag(tag) {
  form.tags = form.tags.filter((item) => item !== tag)
}

useKeyboard((event) => {
  if (matchesAiShortcut(event, aiShortcutText.value)) {
    event.preventDefault()
    aiVisible.value = !aiVisible.value
  }
})

watch(
  () => [form.title, form.content, form.categoryId, form.tags.join(','), form.status, form.isStarred],
  () => {
    if (!ready.value) {
      return
    }
    if (!form.content?.trim()) {
      return
    }
    triggerSave()
  },
)

watch(saveStatus, (value) => {
  if (value === 'error') {
    saveMessage.value = '保存失败，请检查内容后重试。'
  }
  if (value === 'saved') {
    saveMessage.value = ''
  }
})

watch(
  () => route.params.id,
  async (id) => {
    ready.value = false
    Object.assign(form, { title: '', content: '', categoryId: 0, tags: [], status: 0, isStarred: 0 })
    backlinks.value = []
    noteId.value = null
    if (id) {
      await loadDetail(Number(id))
    }
    ready.value = true
  },
  { immediate: true },
)

onMounted(loadBase)
</script>

<template>
  <div class="edit-page">
    <header class="toolbar">
      <button class="btn" @click="router.back()">←</button>
      <input v-model="form.title" class="title" placeholder="无标题..." />

      <select v-model="form.categoryId" class="field" @focus="onCategoryFocus">
        <option :value="0">未分类</option>
        <option v-for="item in categories" :key="item.id" :value="item.id">{{ item.name }}</option>
      </select>

      <div class="tags">
        <span v-for="tag in form.tags" :key="tag" class="tag" @click="removeTag(tag)">#{{ tag }} 脳</span>
        <input
          v-model="tagInput"
          class="tag-input"
          placeholder="标签"
          @keydown.enter.prevent="addTag"
          @blur="addTag"
        />
      </div>

      <span class="status">{{ saveText }}</span>
      <button class="btn" @click="aiVisible = !aiVisible">AI（{{ aiShortcutText }}）</button>
      <button class="btn" @click="form.status = form.status === 1 ? 0 : 1">
        {{ form.status === 1 ? '已发布' : '草稿' }}
      </button>
      <button class="btn" @click="form.isStarred = form.isStarred === 1 ? 0 : 1">
        {{ form.isStarred === 1 ? '已收藏' : '收藏' }}
      </button>
      <button class="btn save" @click="saveNow">保存</button>
    </header>

    <p v-if="saveMessage" class="save-message">{{ saveMessage }}</p>

    <section class="main">
      <div class="editor">
        <NoteEditor
          :model-value="form.content"
          @update:model-value="onEditorInput"
          @selection-change="onEditorSelectionChange"
          @paste-file="onPasteFile"
          @ctrl-link-click="onCtrlLinkClick"
        />
        <WikiLinkSuggest
          :visible="suggest.visible"
          :keyword="suggest.keyword"
          :position="suggest.position"
          @select="onSelectSuggest"
          @close="suggest.visible = false"
        />
      </div>

      <aside v-if="!infoCollapsed" class="info">
        <button class="btn" @click="infoCollapsed = true">收起</button>
        <p>字数：{{ words }}</p>
        <p>行数：{{ lines }}</p>
        <p>阅读：{{ readMinutes }} 分钟</p>

        <div>
          <h4>正向链接</h4>
          <p v-for="item in forwardLinks" :key="item">[[{{ item }}]]</p>
          <p v-if="!forwardLinks.length" class="muted">暂无链接</p>
        </div>

        <BacklinkPanel :list="backlinks" />
        <NoteVersionPanel
          v-if="noteId"
          ref="versionPanelRef"
          :note-id="noteId"
          @restored="onVersionRestored"
        />
      </aside>

      <aside v-else class="info collapsed">
        <button class="btn" @click="infoCollapsed = false">展开</button>
      </aside>
    </section>

    <AiPanel
      :visible="aiVisible"
      :note-id="noteId"
      :note-content="form.content"
      :selected-text="selectedText"
      @close="aiVisible = false"
      @replace-content="onAiReplaceContent"
    />
  </div>
</template>

<style scoped>
.edit-page {
  height: calc(100vh - 104px);
  display: grid;
  grid-template-rows: 56px 1fr;
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-xl);
  overflow: hidden;
}

.toolbar {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 0 10px;
  background: var(--bg-secondary);
  border-bottom: 1px solid var(--border);
}

.title {
  flex: 1;
  min-width: 180px;
  border: 0;
  background: transparent;
  color: var(--text-primary);
  font-size: 20px;
  font-family: var(--font-display);
}

.title:focus,
.tag-input:focus {
  outline: none;
}

.field,
.btn {
  height: 34px;
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-card);
  color: var(--text-primary);
  padding: 0 10px;
}

.btn {
  cursor: pointer;
}

.save {
  background: var(--accent);
  color: #fff;
  border-color: transparent;
}

.tags {
  max-width: 240px;
  min-height: 34px;
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  display: flex;
  align-items: center;
  gap: 4px;
  padding: 0 6px;
  overflow-x: auto;
}

.tag {
  white-space: nowrap;
  font-size: 12px;
  background: var(--accent-dim);
  color: var(--accent-light);
  border-radius: 10px;
  padding: 2px 6px;
  cursor: pointer;
}

.tag-input {
  border: 0;
  background: transparent;
  color: var(--text-primary);
  min-width: 60px;
}

.status {
  color: var(--text-secondary);
  font-size: 13px;
}

.main {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 360px;
  min-height: 0;
}

.save-message {
  margin: 6px 12px 0;
  color: #ff9a9a;
  font-size: 13px;
}

.editor {
  min-height: 0;
  min-width: 0;
  overflow: hidden;
  position: relative;
}

.info {
  border-left: 1px solid var(--border);
  background: var(--bg-secondary);
  padding: 10px;
  overflow-y: auto;
  min-width: 0;
}

.info.collapsed {
  width: 70px;
  display: grid;
  place-items: start center;
}

.muted {
  color: var(--text-muted);
}

:deep(.anchor-focus) {
  outline: 2px solid var(--accent);
  border-radius: 6px;
  transition: outline-color 0.3s ease;
}

@media (max-width: 1280px) {
  .status {
    display: none;
  }

  .tags {
    max-width: 140px;
  }
}

@media (max-width: 1100px) {
  .main {
    grid-template-columns: 1fr;
  }

  .info {
    display: none;
  }
}
</style>

