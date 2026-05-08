<script setup>
import { addCategory, getCategoryTree, removeCategory, updateCategory } from '@/api/category'
import { deleteNote, getBacklinks, getNoteDetail, getNoteList, toggleNoteStar } from '@/api/note'
import CategoryTree from '@/components/category/CategoryTree.vue'
import BacklinkPanel from '@/components/note/BacklinkPanel.vue'
import NoteCard from '@/components/note/NoteCard.vue'
import NoteViewer from '@/components/note/NoteViewer.vue'

const query = reactive({
  keyword: '',
  categoryId: null,
  pageNum: 1,
  pageSize: 20,
  sortBy: 'updateTime',
  isStarred: null,
})

const route = useRoute()
const categoryTree = ref([])
const noteList = ref([])
const currentNote = ref(null)
const backlinks = ref([])
const loading = ref(false)
const renameTargetId = ref(0)
const favoritesMode = computed(() => route.meta.favoritesOnly === true)
const starButtonText = computed(() => (currentNote.value?.isStarred === 1 ? '已收藏' : '收藏'))

async function loadCategories() {
  const response = await getCategoryTree()
  if (response.code === 200) {
    categoryTree.value = response.data || []
  }
}

function findCategoryNodeById(list, id) {
  for (const node of list || []) {
    if (node.id === id) {
      return node
    }
    if (node.children?.length) {
      const target = findCategoryNodeById(node.children, id)
      if (target) {
        return target
      }
    }
  }
  return null
}

async function loadNotes() {
  loading.value = true
  try {
    query.isStarred = favoritesMode.value ? 1 : null
    const response = await getNoteList(query)
    if (response.code !== 200) {
      return
    }
    noteList.value = response.data?.records || []
    if (currentNote.value && !noteList.value.some((note) => note.id === currentNote.value.id)) {
      currentNote.value = null
      backlinks.value = []
    }
    if (!currentNote.value && noteList.value.length > 0) {
      await onSelectNote(noteList.value[0])
    }
  } finally {
    loading.value = false
  }
}

async function onSelectCategory(categoryId) {
  if (favoritesMode.value) {
    return
  }
  const selected = Number(categoryId || 0)
  query.categoryId = selected || null
  query.pageNum = 1
  await loadNotes()
}

async function onToggleCurrentStar() {
  if (!currentNote.value?.id) {
    return
  }
  const noteId = currentNote.value.id
  const response = await toggleNoteStar(noteId)
  if (response.code !== 200) {
    return
  }

  const nextValue = currentNote.value.isStarred === 1 ? 0 : 1
  currentNote.value.isStarred = nextValue
  const listItem = noteList.value.find((note) => note.id === noteId)
  if (listItem) {
    listItem.isStarred = nextValue
  }

  if (favoritesMode.value && nextValue === 0) {
    noteList.value = noteList.value.filter((note) => note.id !== noteId)
    currentNote.value = null
    backlinks.value = []
    if (noteList.value.length > 0) {
      await onSelectNote(noteList.value[0])
    }
  }
}

async function onAddCategory(payload) {
  const parentId = payload?.parentId ?? (query.categoryId ? Number(query.categoryId) : null)
  const response = await addCategory({
    name: '新建分类',
    parentId,
  })
  if (response.code === 200) {
    const createdId = typeof response.data === 'number' ? response.data : Number(response.data?.id || 0)
    await loadCategories()
    if (createdId) {
      query.categoryId = createdId
      renameTargetId.value = createdId
    }
  }
}

async function onRenameCategory(payload) {
  const categoryId = Number(payload?.id || 0)
  const newName = (payload?.name || '').trim()
  const target = findCategoryNodeById(categoryTree.value, categoryId)
  if (!target || !newName || newName === target.name) {
    renameTargetId.value = 0
    return
  }

  const response = await updateCategory(target.id, {
    name: newName,
    parentId: target.parentId ?? 0,
    icon: target.icon || '',
    sortOrder: target.sortOrder ?? 0,
  })
  if (response.code === 200) {
    await loadCategories()
    await loadNotes()
  }
  renameTargetId.value = 0
}

async function onDeleteCategory(categoryId) {
  const id = Number(categoryId || 0)
  if (!id) {
    return
  }
  const target = findCategoryNodeById(categoryTree.value, id)
  if (!target) {
    return
  }

  if (!window.confirm(`确认删除分类“${target.name}”？`)) {
    return
  }

  try {
    const response = await removeCategory(id, false)
    if (response.code === 200) {
      if (query.categoryId === id) {
        query.categoryId = null
      }
      await loadCategories()
      await loadNotes()
      return
    }
  } catch {
    const force = window.confirm('该分类可能包含子分类或笔记，是否强制删除？')
    if (!force) {
      return
    }
    const forceResponse = await removeCategory(id, true)
    if (forceResponse.code === 200) {
      if (query.categoryId === id) {
        query.categoryId = null
      }
      await loadCategories()
      await loadNotes()
    }
  }
}

async function onSelectNote(note) {
  const detailRes = await getNoteDetail(note.id)
  if (detailRes.code === 200) {
    currentNote.value = detailRes.data
  }
  const backlinksRes = await getBacklinks(note.id)
  if (backlinksRes.code === 200) {
    backlinks.value = backlinksRes.data || []
  }
}

async function onDeleteCurrent() {
  if (!currentNote.value) {
    return
  }
  if (!window.confirm('确认将当前笔记移入回收站？')) {
    return
  }
  const response = await deleteNote(currentNote.value.id)
  if (response.code === 200) {
    currentNote.value = null
    backlinks.value = []
    await loadNotes()
  }
}

onMounted(async () => {
  await loadCategories()
  await loadNotes()
})

watch(
  () => route.meta.favoritesOnly,
  async () => {
    query.pageNum = 1
    query.categoryId = null
    currentNote.value = null
    backlinks.value = []
    await loadNotes()
  },
)
</script>

<template>
  <div class="list-layout" :class="{ loading }">
    <aside class="col-left">
      <CategoryTree
        v-if="!favoritesMode"
        :tree="categoryTree"
        :active-id="query.categoryId || 0"
        :rename-target-id="renameTargetId"
        @select="onSelectCategory"
        @add="onAddCategory"
        @rename="onRenameCategory"
        @delete="onDeleteCategory"
      />
      <div v-else class="filter-card">
        <h3>收藏笔记</h3>
        <p>这里只显示已收藏的笔记。</p>
      </div>
    </aside>

    <section class="col-middle">
      <header class="toolbar">
        <input v-model="query.keyword" class="search-input" placeholder="搜索笔记" @keyup.enter="loadNotes" />
        <select v-model="query.sortBy" class="sort-select" @change="loadNotes">
          <option value="updateTime">最近更新</option>
          <option value="createTime">最近创建</option>
          <option value="wordCount">字数优先</option>
        </select>
        <button class="toolbar-btn save" :disabled="!currentNote" @click="onToggleCurrentStar">
          {{ starButtonText }}
        </button>
      </header>
      <div class="note-list">
        <NoteCard
          v-for="note in noteList"
          :key="note.id"
          :note="note"
          :active="currentNote?.id === note.id"
          @select="onSelectNote"
        />
        <p v-if="noteList.length === 0" class="empty">{{ favoritesMode ? '暂无收藏笔记' : '暂无笔记' }}</p>
      </div>
    </section>

    <section class="col-right">
      <div v-if="currentNote" class="preview-wrap">
        <header class="preview-head">
          <h2>{{ currentNote.title }}</h2>
          <div class="ops">
            <RouterLink class="op-btn" :to="`/notes/${currentNote.id}/edit`">编辑</RouterLink>
            <button class="op-btn danger" @click="onDeleteCurrent">删除</button>
          </div>
        </header>

        <div class="meta-line">
          <span>分类：{{ currentNote.categoryName || '未分类' }}</span>
          <span>字数：{{ currentNote.wordCount || 0 }}</span>
          <span>更新时间：{{ currentNote.updateTime || '--' }}</span>
        </div>

        <NoteViewer :model-value="currentNote.content || ''" />
        <BacklinkPanel :list="backlinks" />
      </div>

      <div v-else class="empty-preview page-card">
        <h3>暂无选中笔记</h3>
        <p>请从中间列表选择一篇笔记进行预览。</p>
      </div>
    </section>
  </div>
</template>

<style scoped>
.list-layout {
  display: grid;
  grid-template-columns: 200px 320px minmax(0, 1fr);
  gap: 12px;
  height: calc(100vh - 110px);
}

.col-left,
.col-middle,
.col-right {
  min-height: 0;
}

.col-middle {
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  display: flex;
  flex-direction: column;
}

.toolbar {
  padding: 12px;
  border-bottom: 1px solid var(--border);
  display: grid;
  grid-template-columns: minmax(0, 1fr) 120px 88px;
  gap: 8px;
  align-items: center;
}

.search-input,
.sort-select,
.toolbar-btn {
  border: 1px solid var(--border);
  background: var(--bg-tertiary);
  color: var(--text-primary);
  border-radius: var(--radius-md);
  height: 34px;
  padding: 0 10px;
  width: 100%;
  box-sizing: border-box;
}

.toolbar-btn {
  cursor: pointer;
}

.toolbar-btn.save {
  background: var(--accent);
  color: #fff;
  border-color: transparent;
}

.toolbar-btn:disabled {
  cursor: not-allowed;
  opacity: 0.5;
}

.filter-card {
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  padding: 14px;
  display: grid;
  gap: 8px;
}

.filter-card h3 {
  font-size: 18px;
}

.filter-card p {
  color: var(--text-secondary);
  line-height: 1.6;
}

.note-list {
  flex: 1;
  overflow-y: auto;
  padding: 10px;
  display: grid;
  gap: 8px;
}

.preview-wrap {
  height: 100%;
  display: grid;
  grid-template-rows: auto auto 1fr auto;
  gap: 10px;
}

.preview-head {
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  padding: 12px;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.preview-head h2 {
  font-size: 24px;
}

.ops {
  display: flex;
  gap: 8px;
}

.op-btn {
  border: 1px solid var(--border);
  background: var(--bg-tertiary);
  color: var(--text-primary);
  border-radius: var(--radius-md);
  height: 32px;
  padding: 0 12px;
  display: inline-grid;
  place-items: center;
  cursor: pointer;
}

.op-btn.danger {
  color: #ff8f8f;
}

.meta-line {
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  padding: 8px 12px;
  color: var(--text-secondary);
  display: flex;
  gap: 14px;
  font-size: 13px;
}

.empty {
  color: var(--text-muted);
}

.empty-preview {
  height: 100%;
  place-content: center;
}

@media (max-width: 1200px) {
  .list-layout {
    grid-template-columns: 180px 280px minmax(0, 1fr);
  }
}

@media (max-width: 960px) {
  .list-layout {
    grid-template-columns: 1fr;
    height: auto;
  }
}
</style>
