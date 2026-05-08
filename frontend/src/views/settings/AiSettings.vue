<script setup>
import {
  addProviderConfig,
  deleteProviderConfig,
  getProviderConfigs,
  getProviderTemplates,
  setDefaultProviderConfig,
  testProviderConfig,
  updateProviderConfig,
} from '@/api/aiProvider'
import { getUserInfo, updateAiShortcut } from '@/api/user'
import { useAuthStore } from '@/stores/auth'

const authStore = useAuthStore()

const loading = ref(false)
const templates = ref([])
const configs = ref([])
const notice = ref('')

const modalVisible = ref(false)
const editId = ref(null)
const form = reactive({
  templateId: null,
  alias: '',
  baseUrl: '',
  apiKey: '',
  model: '',
})

const testResultMap = reactive({})
const aiShortcut = ref('Ctrl+Space')

function formatShortcutKey(event) {
  const key = event.key
  if (key === ' ') return 'Space'
  if (key === 'Escape') return 'Esc'
  if (key === 'ArrowUp') return 'Up'
  if (key === 'ArrowDown') return 'Down'
  if (key === 'ArrowLeft') return 'Left'
  if (key === 'ArrowRight') return 'Right'
  if (key.length === 1) return key.toUpperCase()
  return key
}

function onShortcutKeydown(event) {
  event.preventDefault()

  if (event.key === 'Backspace' || event.key === 'Delete') {
    aiShortcut.value = ''
    return
  }

  const keys = []
  if (event.ctrlKey) keys.push('Ctrl')
  if (event.shiftKey) keys.push('Shift')
  if (event.altKey) keys.push('Alt')
  if (event.metaKey) keys.push('Meta')

  const pureModifier = ['Control', 'Shift', 'Alt', 'Meta'].includes(event.key)
  if (!pureModifier) {
    keys.push(formatShortcutKey(event))
  }

  aiShortcut.value = keys.join('+')
}

const activeTemplate = computed(() => templates.value.find((item) => item.id === form.templateId) || null)
const activeTemplateModels = computed(() => {
  if (!activeTemplate.value?.models) {
    return []
  }
  return String(activeTemplate.value.models)
    .split(',')
    .map((item) => item.trim())
    .filter(Boolean)
})

function maskKey(key = '') {
  if (!key) {
    return '--'
  }
  if (key.length <= 8) {
    return `${key.slice(0, 2)}****`
  }
  return `${key.slice(0, 4)}****${key.slice(-3)}`
}

async function loadData() {
  loading.value = true
  try {
    const [templateRes, configRes] = await Promise.all([getProviderTemplates(), getProviderConfigs()])
    if (templateRes.code === 200) {
      templates.value = templateRes.data || []
    }
    if (configRes.code === 200) {
      configs.value = configRes.data || []
    }
    const userRes = await getUserInfo()
    if (userRes.code === 200) {
      aiShortcut.value = userRes.data?.aiShortcut || 'Ctrl+Space'
    }
  } finally {
    loading.value = false
  }
}

async function saveAiShortcut() {
  const response = await updateAiShortcut({ aiShortcut: aiShortcut.value })
  if (response.code === 200) {
    authStore.setUserInfo({ ...(authStore.userInfo || {}), aiShortcut: aiShortcut.value })
    notice.value = 'AI 快捷键已保存。'
  } else {
    notice.value = 'AI 快捷键保存失败。'
  }
}

function openCreateModal() {
  editId.value = null
  form.templateId = templates.value[0]?.id || null
  form.alias = ''
  form.baseUrl = templates.value[0]?.baseUrl || ''
  form.apiKey = ''
  form.model = templates.value[0]?.defaultModel || ''
  modalVisible.value = true
}

function openEditModal(item) {
  editId.value = item.id
  form.templateId = item.templateId || null
  form.alias = item.alias || ''
  form.baseUrl = item.baseUrl || ''
  form.apiKey = ''
  form.model = item.model || ''
  modalVisible.value = true
}

function onTemplateChange() {
  const selected = templates.value.find((item) => item.id === form.templateId)
  if (!selected) {
    return
  }
  form.baseUrl = selected.baseUrl || ''
  if (!form.model) {
    form.model = selected.defaultModel || ''
  }
}

async function saveConfig() {
  const payload = {
    templateId: form.templateId,
    alias: form.alias,
    baseUrl: form.baseUrl,
    apiKey: form.apiKey,
    model: form.model,
  }
  const response = editId.value
    ? await updateProviderConfig(editId.value, payload)
    : await addProviderConfig(payload)

  if (response.code === 200) {
    modalVisible.value = false
    notice.value = editId.value ? '配置已更新。' : '配置已创建。'
    await loadData()
  } else {
    notice.value = '保存失败，请检查输入。'
  }
}

async function removeConfig(id) {
  if (!window.confirm('确认删除该 AI 配置？')) {
    return
  }
  const response = await deleteProviderConfig(id)
  if (response.code === 200) {
    notice.value = '配置已删除。'
    await loadData()
  }
}

async function setDefault(id) {
  const response = await setDefaultProviderConfig(id)
  if (response.code === 200) {
    notice.value = '已设为默认配置。'
    await loadData()
  }
}

async function testConfig(id) {
  testResultMap[id] = '测试中...'
  const response = await testProviderConfig(id)
  if (response.code === 200) {
    const result = response.data || {}
    testResultMap[id] = result.success
      ? `连接成功（${result.latencyMs || 0}ms）`
      : `连接失败：${result.errorMessage || '未知错误'}`
  } else {
    testResultMap[id] = '连接测试失败'
  }
}

onMounted(loadData)
</script>

<template>
  <section class="ai-settings">
    <header class="head-row">
      <h3>AI 提供商配置</h3>
      <button class="x-btn" :disabled="loading" @click="openCreateModal">+ 新增提供商</button>
    </header>

    <p v-if="notice" class="notice">{{ notice }}</p>

    <div class="config-list">
      <article v-for="item in configs" :key="item.id" class="config-card">
        <header>
          <div>
            <h4>{{ item.alias || item.templateName }}</h4>
            <small>{{ item.templateName || '自定义提供商' }}</small>
          </div>
          <span v-if="item.isDefault === 1" class="default-tag">默认</span>
        </header>

        <p>模型：{{ item.model }}</p>
        <p>Key：{{ maskKey(item.apiKey) }}</p>
        <p class="base">{{ item.baseUrl }}</p>
        <p v-if="testResultMap[item.id]" class="test-msg">{{ testResultMap[item.id] }}</p>

        <footer class="action-row">
          <button class="small-btn" @click="setDefault(item.id)">设为默认</button>
          <button class="small-btn" @click="openEditModal(item)">编辑</button>
          <button class="small-btn" @click="testConfig(item.id)">测试连接</button>
          <button class="small-btn danger" @click="removeConfig(item.id)">删除</button>
        </footer>
      </article>
    </div>

    <section class="shortcut-card">
      <h4>调用 AI 的快捷键</h4>
      <div class="shortcut-row">
        <input v-model="aiShortcut" maxlength="30" placeholder="例如 Ctrl+Space" @keydown="onShortcutKeydown" />
        <button class="x-btn" @click="saveAiShortcut">保存快捷键</button>
      </div>
    </section>

    <div v-if="modalVisible" class="modal-mask" @click.self="modalVisible = false">
      <div class="modal-card">
        <header class="modal-head">
          <h4>{{ editId ? '编辑配置' : '新增配置' }}</h4>
          <button class="small-btn" @click="modalVisible = false">关闭</button>
        </header>

        <label>
          <span>提供商模板</span>
          <select v-model="form.templateId" @change="onTemplateChange">
            <option v-for="item in templates" :key="item.id" :value="item.id">{{ item.name }}</option>
          </select>
        </label>

        <label>
          <span>别名</span>
          <input v-model="form.alias" placeholder="选填，默认使用模板名称" />
        </label>

        <label>
          <span>API Base URL</span>
          <input v-model="form.baseUrl" placeholder="https://api.xxx.com" />
        </label>

        <label>
          <span>API Key</span>
          <input v-model="form.apiKey" type="password" placeholder="请输入 API Key" />
        </label>

        <label>
          <span>模型</span>
          <input v-model="form.model" placeholder="请输入模型名称" />
          <small v-if="activeTemplateModels.length">推荐：{{ activeTemplateModels.join(' / ') }}</small>
        </label>

        <footer class="modal-foot">
          <button class="small-btn" @click="modalVisible = false">取消</button>
          <button class="x-btn" @click="saveConfig">保存</button>
        </footer>
      </div>
    </div>
  </section>
</template>

<style scoped>
.ai-settings {
  display: grid;
  gap: 12px;
}

.head-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.notice {
  color: var(--accent-light);
}

.config-list {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(260px, 1fr));
  gap: 12px;
}

.shortcut-card {
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  background: var(--bg-secondary);
  padding: 12px;
  display: grid;
  gap: 8px;
}

.shortcut-row {
  display: grid;
  grid-template-columns: 1fr auto;
  gap: 8px;
}

.config-card {
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  background: var(--bg-secondary);
  padding: 12px;
  display: grid;
  gap: 8px;
}

.config-card header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
}

.config-card small,
.config-card p {
  color: var(--text-secondary);
}

.default-tag {
  border-radius: 999px;
  background: rgba(93, 170, 111, 0.2);
  color: #7dc48e;
  font-size: 12px;
  padding: 2px 8px;
}

.base {
  word-break: break-all;
}

.action-row {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.x-btn,
.small-btn {
  height: 32px;
  border-radius: var(--radius-md);
  cursor: pointer;
}

.x-btn {
  border: 0;
  background: var(--accent);
  color: #fff;
  padding: 0 12px;
}

.small-btn {
  border: 1px solid var(--border);
  background: var(--bg-tertiary);
  color: var(--text-secondary);
  padding: 0 10px;
}

.small-btn.danger {
  color: #ff8f8f;
}

.test-msg {
  color: var(--accent-light);
  font-size: 12px;
}

.modal-mask {
  position: fixed;
  inset: 0;
  background: rgba(0, 0, 0, 0.45);
  display: grid;
  place-items: center;
  z-index: 1300;
}

.modal-card {
  width: min(540px, calc(100vw - 30px));
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-xl);
  padding: 14px;
  display: grid;
  gap: 10px;
}

.modal-head,
.modal-foot {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

label {
  display: grid;
  gap: 6px;
}

label span,
small {
  color: var(--text-secondary);
  font-size: 13px;
}

input,
select {
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-tertiary);
  color: var(--text-primary);
  height: 36px;
  padding: 0 10px;
}
</style>
