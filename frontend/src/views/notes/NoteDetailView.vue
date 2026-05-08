<script setup>
import { getBacklinks, getLinkedNotes, getNoteDetail, toggleNoteStar } from '@/api/note'
import BacklinkPanel from '@/components/note/BacklinkPanel.vue'
import NoteVersionPanel from '@/components/note/NoteVersionPanel.vue'
import NoteViewer from '@/components/note/NoteViewer.vue'

const route = useRoute()
const router = useRouter()

const loading = ref(false)
const note = ref(null)
const backlinks = ref([])
const linked = ref({ outgoing: [], incoming: [] })

async function loadDetail(id) {
  if (!id) {
    return
  }
  loading.value = true
  try {
    const [detailRes, backlinkRes, linkedRes] = await Promise.all([
      getNoteDetail(id),
      getBacklinks(id),
      getLinkedNotes(id),
    ])

    if (detailRes.code === 200) {
      const data = detailRes.data || {}
      const tags = Array.isArray(data.tags)
        ? data.tags
        : typeof data.tags === 'string'
          ? data.tags.split(',').map((item) => item.trim()).filter(Boolean)
          : []
      note.value = { ...data, tags }
    }
    if (backlinkRes.code === 200) {
      backlinks.value = backlinkRes.data || []
    }
    if (linkedRes.code === 200) {
      linked.value = linkedRes.data || { outgoing: [], incoming: [] }
    }
  } finally {
    loading.value = false
  }
}

async function onToggleStar() {
  if (!note.value?.id) {
    return
  }
  const response = await toggleNoteStar(note.value.id)
  if (response.code === 200) {
    note.value.isStar = note.value.isStar === 1 ? 0 : 1
  }
}

watch(
  () => route.params.id,
  (id) => {
    if (id) {
      loadDetail(Number(id))
    }
  },
  { immediate: true },
)
</script>

<template>
  <section class="detail-page" :class="{ loading }">
    <header class="head-card">
      <div class="head-left">
        <button class="x-btn" @click="router.back()">返回</button>
        <h1>{{ note?.title || '笔记详情' }}</h1>
      </div>

      <div class="head-right">
        <button class="x-btn" @click="onToggleStar">{{ note?.isStar === 1 ? '取消收藏' : '收藏' }}</button>
        <RouterLink v-if="note?.id" class="x-btn primary" :to="`/notes/${note.id}/edit`">编辑</RouterLink>
      </div>
    </header>

    <div class="meta-row">
      <span>分类：{{ note?.categoryName || '未分类' }}</span>
      <span>字数：{{ note?.wordCount || 0 }}</span>
      <span>更新时间：{{ note?.updateTime || '--' }}</span>
    </div>

    <div class="tag-row">
      <span v-for="tag in note?.tags || []" :key="tag" class="tag">#{{ tag }}</span>
      <span v-if="!(note?.tags || []).length" class="empty">暂无标签</span>
    </div>

    <div class="content-grid">
      <section class="viewer-wrap">
        <NoteViewer :model-value="note?.content || ''" />
      </section>

      <aside class="side-panel">
        <div class="link-card">
          <h4>正向链接</h4>
          <RouterLink v-for="item in linked.outgoing || []" :key="item.id" class="link-item" :to="`/notes/${item.id}`">
            {{ item.title }}
          </RouterLink>
          <p v-if="!(linked.outgoing || []).length" class="empty">暂无</p>
        </div>

        <BacklinkPanel :list="backlinks" />
        <NoteVersionPanel v-if="note?.id" :note-id="note.id" @restored="loadDetail(note.id)" />
      </aside>
    </div>
  </section>
</template>

<style scoped>
.detail-page {
  display: grid;
  gap: 12px;
}

.head-card {
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  padding: 12px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
}

.head-left {
  display: flex;
  align-items: center;
  gap: 10px;
}

.head-left h1 {
  font-size: 26px;
  font-family: var(--font-display);
}

.head-right {
  display: flex;
  gap: 8px;
}

.x-btn {
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  height: 34px;
  background: var(--bg-tertiary);
  color: var(--text-primary);
  padding: 0 12px;
  cursor: pointer;
}

.x-btn.primary {
  border: 0;
  background: var(--accent);
  color: #fff;
  display: inline-grid;
  place-items: center;
}

.meta-row,
.tag-row {
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  padding: 10px 12px;
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  color: var(--text-secondary);
}

.tag {
  border-radius: 999px;
  background: var(--accent-dim);
  color: var(--accent-light);
  font-size: 12px;
  padding: 2px 8px;
}

.content-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 320px;
  gap: 12px;
}

.viewer-wrap {
  min-height: 560px;
}

.side-panel {
  display: grid;
  gap: 10px;
  align-content: start;
}

.link-card {
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-card);
  padding: 10px;
  display: grid;
  gap: 8px;
}

.link-item {
  color: var(--text-secondary);
  border-radius: var(--radius-sm);
  padding: 6px 8px;
}

.link-item:hover {
  background: var(--bg-tertiary);
  color: var(--text-primary);
}

.empty {
  color: var(--text-muted);
}

@media (max-width: 1080px) {
  .content-grid {
    grid-template-columns: 1fr;
  }
}
</style>
