<script setup>
import { clearTrashNotes, forceDeleteNote, getTrashNotes, restoreNote } from '@/api/note'

const loading = ref(false)
const keyword = ref('')
const records = ref([])
const page = reactive({ pageNum: 1, pageSize: 12, total: 0, pages: 0 })
const message = ref('')

async function loadTrash(nextPage = page.pageNum) {
  loading.value = true
  message.value = ''
  try {
    page.pageNum = nextPage
    const response = await getTrashNotes({
      keyword: keyword.value.trim(),
      pageNum: page.pageNum,
      pageSize: page.pageSize,
    })
    if (response.code === 200) {
      records.value = response.data?.records || []
      page.total = Number(response.data?.total || 0)
      page.pages = Number(response.data?.pages || 0)
    } else {
      message.value = response.message || '加载回收站失败'
    }
  } finally {
    loading.value = false
  }
}

async function onRestore(note) {
  if (!window.confirm(`确认恢复「${note.title}」？`)) {
    return
  }
  const response = await restoreNote(note.id)
  if (response.code === 200) {
    await loadTrash()
    message.value = '笔记已恢复'
    return
  }
  message.value = response.message || '恢复失败'
}

async function onForceDelete(note) {
  if (!window.confirm(`彻底删除「${note.title}」？该操作不可恢复。`)) {
    return
  }
  const response = await forceDeleteNote(note.id)
  if (response.code === 200) {
    await loadTrash(Math.min(page.pageNum, Math.max(1, page.pages)))
    message.value = '已彻底删除'
    return
  }
  message.value = response.message || '彻底删除失败'
}

async function onClearTrash() {
  if (!records.value.length || !window.confirm('确认清空回收站？该操作不可恢复。')) {
    return
  }
  const response = await clearTrashNotes()
  if (response.code === 200) {
    await loadTrash(1)
    message.value = '回收站已清空'
    return
  }
  message.value = response.message || '清空失败'
}

onMounted(() => loadTrash(1))
</script>

<template>
  <section class="trash-page" :class="{ loading }">
    <header class="head-card">
      <div>
        <h1>回收站</h1>
        <p>删除的笔记会保留在这里，恢复后标签和双链关系原样保留。</p>
      </div>
      <div class="head-actions">
        <input v-model="keyword" class="search-input" placeholder="搜索回收站" @keyup.enter="loadTrash(1)" />
        <button class="x-btn" @click="loadTrash(1)">搜索</button>
        <button class="x-btn danger" :disabled="!records.length" @click="onClearTrash">清空回收站</button>
      </div>
    </header>

    <p v-if="message" class="message">{{ message }}</p>

    <div class="trash-list">
      <article v-for="item in records" :key="item.id" class="trash-card">
        <div>
          <h3>{{ item.title }}</h3>
          <p>{{ item.summary || '暂无摘要' }}</p>
          <div class="meta">
            <span>字数：{{ item.wordCount || 0 }}</span>
            <span>删除时间：{{ item.deleteTime || item.updateTime || '--' }}</span>
          </div>
        </div>
        <div class="card-actions">
          <button class="x-btn primary" @click="onRestore(item)">恢复</button>
          <button class="x-btn danger" @click="onForceDelete(item)">彻底删除</button>
        </div>
      </article>
      <div v-if="!records.length" class="empty-card">
        <h3>回收站为空</h3>
        <p>被删除的笔记会出现在这里。</p>
      </div>
    </div>

    <footer v-if="page.pages > 1" class="pager">
      <button class="x-btn" :disabled="page.pageNum <= 1" @click="loadTrash(page.pageNum - 1)">上一页</button>
      <span>{{ page.pageNum }} / {{ page.pages }}</span>
      <button class="x-btn" :disabled="page.pageNum >= page.pages" @click="loadTrash(page.pageNum + 1)">下一页</button>
    </footer>
  </section>
</template>

<style scoped>
.trash-page { display: grid; gap: 12px; }
.head-card,
.trash-card,
.empty-card,
.message,
.pager {
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  padding: 14px;
}
.head-card { display: flex; justify-content: space-between; gap: 12px; align-items: center; }
.head-card h1 { font-size: 28px; font-family: var(--font-display); }
.head-card p,
.trash-card p,
.meta { color: var(--text-secondary); }
.head-actions { display: flex; gap: 8px; align-items: center; }
.search-input {
  width: 220px;
  height: 34px;
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-tertiary);
  color: var(--text-primary);
  padding: 0 10px;
}
.trash-list { display: grid; gap: 10px; }
.trash-card { display: flex; justify-content: space-between; gap: 12px; }
.trash-card h3 { margin-bottom: 6px; }
.meta { display: flex; gap: 12px; font-size: 13px; margin-top: 8px; }
.card-actions { display: flex; gap: 8px; align-items: center; flex-shrink: 0; }
.x-btn {
  height: 34px;
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-tertiary);
  color: var(--text-primary);
  padding: 0 12px;
  cursor: pointer;
}
.x-btn.primary { border: 0; background: var(--accent); color: #fff; }
.x-btn.danger { color: #ff8f8f; }
.x-btn:disabled { opacity: .5; cursor: not-allowed; }
.empty-card { text-align: center; color: var(--text-secondary); }
.pager { display: flex; justify-content: center; gap: 12px; align-items: center; }
@media (max-width: 900px) {
  .head-card,
  .trash-card,
  .head-actions { flex-direction: column; align-items: stretch; }
  .search-input { width: 100%; }
}
</style>
