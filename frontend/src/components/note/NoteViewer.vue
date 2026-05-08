<script setup>
import { MdPreview } from 'md-editor-v3'
import 'md-editor-v3/lib/preview.css'

defineProps({
  modelValue: {
    type: String,
    default: '',
  },
})

const previewId = `note-preview-${Math.random().toString(36).slice(2)}`
</script>

<template>
  <div class="viewer-wrap">
    <MdPreview :editor-id="previewId" :model-value="modelValue" preview-theme="github" />
  </div>
</template>

<style scoped>
.viewer-wrap {
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  padding: 12px;
  height: 100%;
  overflow: auto;
}

:deep(.md-editor-preview-wrapper) {
  background: transparent;
  color: var(--text-primary);
  font-family: var(--font-body);
}
</style>
