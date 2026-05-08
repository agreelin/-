<script setup>
import { MdEditor } from 'md-editor-v3'
import { useThemeStore } from '@/stores/theme'
import 'md-editor-v3/lib/style.css'

const props = defineProps({
  modelValue: {
    type: String,
    default: '',
  },
})

const emit = defineEmits(['update:modelValue', 'selection-change', 'paste-file', 'ctrl-link-click'])

const themeStore = useThemeStore()
const editorTheme = computed(() => (themeStore.isDark ? 'dark' : 'light'))
const editorWrapperRef = ref(null)

function emitSelection() {
  const wrapper = editorWrapperRef.value
  if (!wrapper) {
    return
  }
  const selection = window.getSelection()
  const selectedText = selection?.toString()?.trim() || ''
  const hasSelectionInEditor = selection && wrapper.contains(selection.anchorNode)
  emit('selection-change', hasSelectionInEditor ? selectedText : '')
}

function emitPasteFiles(files = []) {
  files.forEach((file) => {
    if (file) {
      emit('paste-file', file)
    }
  })
}

function onPaste(event) {
  const items = Array.from(event.clipboardData?.items || [])
  const files = items
    .map((item) => (item.kind === 'file' ? item.getAsFile() : null))
    .filter(Boolean)
  if (!files.length) {
    return
  }
  event.preventDefault()
  emitPasteFiles(files)
}

function onDrop(event) {
  const files = Array.from(event.dataTransfer?.files || [])
  if (!files.length) {
    return
  }
  event.preventDefault()
  emitPasteFiles(files)
}

function onDragOver(event) {
  event.preventDefault()
}

function onClick(event) {
  if (!event.ctrlKey) {
    return
  }
  const target = event.target
  if (!(target instanceof HTMLElement)) {
    return
  }

  const anchor = target.closest('a')
  if (anchor) {
    event.preventDefault()
    event.stopPropagation()
    emit('ctrl-link-click', {
      type: 'anchor',
      href: anchor.getAttribute('href') || '',
      text: (anchor.textContent || '').trim(),
    })
    return
  }

  const text = (target.textContent || '').trim()
  const wikiMatch = text.match(/\[\[([^\]]+)\]\]/)
  if (wikiMatch?.[1]) {
    event.preventDefault()
    event.stopPropagation()
    emit('ctrl-link-click', {
      type: 'wiki',
      text: wikiMatch[1].trim(),
      raw: wikiMatch[0],
    })
  }
}

onMounted(() => {
  const wrapper = editorWrapperRef.value
  wrapper?.addEventListener('mouseup', emitSelection)
  wrapper?.addEventListener('keyup', emitSelection)
  wrapper?.addEventListener('paste', onPaste)
  wrapper?.addEventListener('drop', onDrop)
  wrapper?.addEventListener('dragover', onDragOver)
  wrapper?.addEventListener('click', onClick)
})

onBeforeUnmount(() => {
  const wrapper = editorWrapperRef.value
  wrapper?.removeEventListener('mouseup', emitSelection)
  wrapper?.removeEventListener('keyup', emitSelection)
  wrapper?.removeEventListener('paste', onPaste)
  wrapper?.removeEventListener('drop', onDrop)
  wrapper?.removeEventListener('dragover', onDragOver)
  wrapper?.removeEventListener('click', onClick)
})
</script>

<template>
  <div ref="editorWrapperRef" class="note-editor-wrap">
    <MdEditor
      class="note-editor"
      :model-value="modelValue"
      :theme="editorTheme"
      language="zh-CN"
      preview-theme="github"
      @update:model-value="emit('update:modelValue', $event)"
    />
  </div>
</template>

<style scoped>
.note-editor {
  height: 100%;
}

.note-editor-wrap {
  height: 100%;
}

:deep(.md-editor) {
  background: var(--bg-card);
  color: var(--text-primary);
}
</style>
