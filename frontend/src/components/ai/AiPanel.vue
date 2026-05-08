<script setup>
import { chatSse, continueSse, polishSse, expandSse, summarizeWithContext } from '@/api/ai'
import AiStreamText from './AiStreamText.vue'

const props = defineProps({
  visible: {
    type: Boolean,
    default: false,
  },
  noteId: {
    type: [Number, String],
    default: null,
  },
  noteContent: {
    type: String,
    default: '',
  },
  selectedText: {
    type: String,
    default: '',
  },
})

const emit = defineEmits(['close', 'replace-content'])

const tabs = [
  { key: 'chat', label: '自由对话' },
  { key: 'continue', label: '续写' },
  { key: 'polish', label: '润色' },
  { key: 'expand', label: '扩展' },
  { key: 'summary', label: '摘要' },
]

const activeTab = ref('chat')
const inputText = ref('')
const messages = ref([])
const streaming = ref(false)
const inputRef = ref(null)
const chatSessionId = ref(buildSessionId())

const selectedTargetText = computed(() => (props.selectedText || '').trim())
const fullTargetText = computed(() => (props.noteContent || '').trim())
const usingSelectedText = computed(() => selectedTargetText.value.length > 0)
const effectiveTargetText = computed(() => selectedTargetText.value || fullTargetText.value)
const scopeTip = computed(() => {
  if (usingSelectedText.value) {
    return `当前将使用“已选中内容”（${selectedTargetText.value.length} 字）作为处理对象。`
  }
  if (fullTargetText.value) {
    return `当前将使用“整篇笔记内容”（${fullTargetText.value.length} 字）作为处理对象。`
  }
  return '当前无可用笔记内容，请先输入或选中内容。'
})

function onEscClose(event) {
  if (event.key === 'Escape' && props.visible) {
    emit('close')
  }
}

function buildSessionId() {
  return `editor-ai-session-${Date.now()}-${Math.random().toString(36).slice(2, 8)}`
}

function createNewChat() {
  if (streaming.value) {
    return
  }
  messages.value = []
  inputText.value = ''
  chatSessionId.value = buildSessionId()
  nextTick(resizeInput)
}

function actionText(tabKey) {
  const map = {
    continue: '执行续写',
    polish: '执行润色',
    expand: '执行扩展',
    summary: '执行摘要',
  }
  return map[tabKey] || '提问'
}

function canReplace(item, index) {
  if (item.role !== 'assistant') {
    return false
  }
  if (!item.text?.trim()) {
    return false
  }
  return !(streaming.value && index === messages.value.length - 1)
}

function replaceContent(item, mode = 'replace_all') {
  if (!item?.text?.trim()) {
    return
  }
  emit('replace-content', {
    content: item.text,
    mode,
  })
}

function resizeInput() {
  const element = inputRef.value
  if (!element) {
    return
  }
  element.style.height = 'auto'
  const nextHeight = Math.min(Math.max(element.scrollHeight, 40), 140)
  element.style.height = `${nextHeight}px`
}

function onInputChange() {
  resizeInput()
}

function appendAiChunk(aiMessage, chunk) {
  if (!chunk) {
    return
  }
  if (aiMessage.thinking) {
    aiMessage.text = ''
    aiMessage.thinking = false
  }
  aiMessage.text += chunk
}

async function sendMessage() {
  if (streaming.value) {
    return
  }

  const userText = inputText.value.trim()
  if (activeTab.value === 'chat' && !userText) {
    return
  }

  if (activeTab.value !== 'chat' && !effectiveTargetText.value) {
    messages.value.push({ role: 'assistant', text: '请先在编辑器中输入内容，或选中一段文本后再调用 AI 功能。' })
    return
  }

  const displayUserText = userText || `${actionText(activeTab.value)}（目标：${usingSelectedText.value ? '选中内容' : '整篇笔记'}）`
  inputText.value = ''
  nextTick(resizeInput)
  messages.value.push({ role: 'user', text: displayUserText })

  const aiMessage = { role: 'assistant', text: '', thinking: true }
  messages.value.push(aiMessage)
  streaming.value = true

  try {
    if (activeTab.value === 'summary') {
      const response = await summarizeWithContext({
        noteId: props.noteId,
        selectedText: selectedTargetText.value,
        fullText: fullTargetText.value,
        instruction: userText,
      })
      aiMessage.thinking = false
      aiMessage.text = response?.data || '摘要已生成。'
    } else if (activeTab.value === 'continue') {
      await continueSse(
        {
          noteId: props.noteId,
          selectedText: selectedTargetText.value,
          fullText: fullTargetText.value,
          instruction: userText,
        },
        (chunk) => {
          appendAiChunk(aiMessage, chunk)
        },
      )
    } else if (activeTab.value === 'polish') {
      await polishSse(
        {
          noteId: props.noteId,
          selectedText: selectedTargetText.value,
          fullText: fullTargetText.value,
          style: 'formal',
          instruction: userText,
        },
        (chunk) => {
          appendAiChunk(aiMessage, chunk)
        },
      )
    } else if (activeTab.value === 'expand') {
      await expandSse(
        {
          noteId: props.noteId,
          selectedText: selectedTargetText.value,
          fullText: fullTargetText.value,
          instruction: userText,
        },
        (chunk) => {
          appendAiChunk(aiMessage, chunk)
        },
      )
    } else {
      const history = messages.value.slice(0, -1).map((item) => ({ role: item.role, content: item.text }))
      await chatSse(
        {
          sessionId: chatSessionId.value,
          noteId: props.noteId,
          selectedText: selectedTargetText.value,
          fullText: fullTargetText.value,
          message: userText,
          history,
        },
        (chunk) => {
          appendAiChunk(aiMessage, chunk)
        },
      )
    }
  } catch {
    aiMessage.thinking = false
    aiMessage.text = 'AI 请求失败，请稍后重试。'
  } finally {
    if (aiMessage.thinking && !aiMessage.text) {
      aiMessage.thinking = false
      aiMessage.text = 'AI 思考完成，但暂未返回有效内容。'
    }
    streaming.value = false
  }
}

watch(
  () => props.visible,
  (visible) => {
    if (visible) {
      nextTick(resizeInput)
    }
  },
)

watch(inputText, () => {
  nextTick(resizeInput)
})

onMounted(() => {
  window.addEventListener('keydown', onEscClose)
  nextTick(resizeInput)
})

onBeforeUnmount(() => {
  window.removeEventListener('keydown', onEscClose)
})
</script>

<template>
  <Transition name="slide-right">
    <aside v-if="visible" class="ai-panel">
      <header class="head">
        <div class="title">AI 写作助手</div>
        <div class="head-actions">
          <button class="new-chat-btn" :disabled="streaming" @click="createNewChat">新建对话</button>
          <button class="close-btn" @click="emit('close')">×</button>
        </div>
      </header>

      <div class="tab-row">
        <button
          v-for="tab in tabs"
          :key="tab.key"
          class="tab-btn"
          :class="{ active: activeTab === tab.key }"
          @click="activeTab = tab.key"
        >
          {{ tab.label }}
        </button>
      </div>

      <p class="scope-tip">{{ scopeTip }}</p>

      <div class="chat-list">
        <div v-for="(item, index) in messages" :key="index" class="bubble" :class="item.role">
          <AiStreamText v-if="item.role === 'assistant'" :text="item.text" :streaming="streaming && index === messages.length - 1" />
          <div v-if="item.role === 'assistant' && item.thinking && streaming && index === messages.length - 1" class="thinking">
            AI 正在思考中...
          </div>
          <span v-if="item.role !== 'assistant'">{{ item.text }}</span>
          <div v-if="canReplace(item, index)" class="replace-actions">
            <button class="replace-btn" @click="replaceContent(item, 'replace_all')">全量替换</button>
            <button class="replace-btn" @click="replaceContent(item, 'replace_selection')">替换选中片段</button>
            <button class="replace-btn" @click="replaceContent(item, 'append')">追加到末尾</button>
          </div>
        </div>
      </div>

      <footer class="input-row">
        <textarea
          ref="inputRef"
          v-model="inputText"
          class="input"
          :placeholder="activeTab === 'chat' ? '输入你的问题，Enter 发送，Shift+Enter 换行' : '可选：输入补充要求（不填也可直接执行）'"
          @input="onInputChange"
          @keydown.enter.exact.prevent="sendMessage"
        />
        <button class="send-btn" :disabled="streaming" @click="sendMessage">发送</button>
      </footer>
    </aside>
  </Transition>
</template>

<style scoped>
.ai-panel {
  position: fixed;
  top: 56px;
  right: 0;
  width: 360px;
  bottom: 0;
  background: var(--bg-secondary);
  border-left: 1px solid var(--border);
  z-index: 300;
  display: grid;
  grid-template-rows: auto auto auto 1fr auto;
  min-height: 0;
}

.head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 10px 12px;
  border-bottom: 1px solid var(--border);
}

.title {
  font-weight: 700;
  font-size: 14px;
}

.head-actions {
  display: flex;
  align-items: center;
  gap: 8px;
}

.new-chat-btn {
  border: 1px solid var(--border);
  background: var(--bg-tertiary);
  color: var(--text-secondary);
  border-radius: var(--radius-md);
  height: 28px;
  padding: 0 10px;
  font-size: 12px;
  cursor: pointer;
}

.new-chat-btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.close-btn {
  border: 0;
  background: var(--bg-tertiary);
  color: var(--text-secondary);
  width: 28px;
  height: 28px;
  border-radius: 50%;
  cursor: pointer;
}

.tab-row {
  display: flex;
  gap: 6px;
  padding: 8px 10px 6px;
  border-bottom: 1px solid var(--border);
  overflow-x: auto;
}

.tab-btn {
  border: 1px solid var(--border);
  background: var(--bg-card);
  color: var(--text-secondary);
  border-radius: var(--radius-md);
  padding: 3px 10px;
  height: 28px;
  white-space: nowrap;
  cursor: pointer;
  font-size: 12px;
}

.tab-btn.active {
  color: #fff;
  background: var(--accent);
  border-color: transparent;
}

.scope-tip {
  margin: 0;
  padding: 6px 12px 8px;
  color: var(--text-muted);
  font-size: 12px;
  border-bottom: 1px solid var(--border);
  line-height: 1.4;
}

.chat-list {
  padding: 10px 10px 8px;
  overflow-y: auto;
  display: grid;
  align-content: start;
  grid-auto-rows: max-content;
  gap: 8px;
  min-height: 0;
}

.bubble {
  border-radius: var(--radius-md);
  padding: 8px 10px;
  font-size: 14px;
  line-height: 1.5;
  display: grid;
  gap: 6px;
  width: 100%;
  box-sizing: border-box;
  white-space: pre-wrap;
  word-break: break-word;
}

.bubble.user {
  background: var(--accent-dim);
  margin-left: 14%;
}

.bubble.assistant {
  background: var(--bg-card);
  border: 1px solid var(--border);
  margin-right: 8%;
}

.replace-btn {
  justify-self: start;
  border: 1px solid var(--border);
  background: var(--bg-tertiary);
  color: var(--text-primary);
  border-radius: var(--radius-md);
  height: 30px;
  padding: 0 10px;
  cursor: pointer;
}

.replace-btn:hover {
  border-color: var(--accent-light);
}

.replace-actions {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
  margin-top: 2px;
}

.input-row {
  border-top: 1px solid var(--border);
  padding: 8px 10px 10px;
  display: grid;
  gap: 6px;
  background: var(--bg-secondary);
}

.input {
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-tertiary);
  color: var(--text-primary);
  min-height: 40px;
  max-height: 140px;
  resize: none;
  overflow-y: auto;
  padding: 8px 10px;
  line-height: 1.45;
}

.thinking {
  color: var(--text-muted);
  font-size: 12px;
}

.send-btn {
  border: 0;
  background: var(--accent);
  color: #fff;
  border-radius: var(--radius-md);
  height: 34px;
  cursor: pointer;
  font-weight: 600;
}

.send-btn:disabled {
  opacity: 0.65;
  cursor: not-allowed;
}

.slide-right-enter-active,
.slide-right-leave-active {
  transition: transform var(--transition-normal), opacity var(--transition-normal);
}

.slide-right-enter-from,
.slide-right-leave-to {
  transform: translateX(100%);
  opacity: 0;
}
</style>
