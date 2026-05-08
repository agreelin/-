<script setup>
import { computed } from 'vue'
import { useThemeStore } from '@/stores/theme'

const themeStore = useThemeStore()

const themes = [
  { key: 'warm', name: '温暖人文', desc: '经典暖棕色调', preview: 'linear-gradient(135deg,#2a241d,#e8834a)' },
  { key: 'minimal', name: '极简主义', desc: '黑白纯粹风格', preview: 'linear-gradient(135deg,#ffffff,#1a1a1a)' },
  { key: 'dark-tech', name: '暗夜科技', desc: '深色科技质感', preview: 'linear-gradient(135deg,#141418,#ff6b35)' },
  { key: 'forest', name: '自然森林', desc: '沉静绿意氛围', preview: 'linear-gradient(135deg,#1a2318,#5daa6f)' },
  { key: 'ocean', name: '清新海洋', desc: '冷静海洋蓝调', preview: 'linear-gradient(135deg,#101d2e,#38b2d8)' },
]

const modes = [
  { key: 'light', name: '明亮' },
  { key: 'dark', name: '深色' },
  { key: 'auto', name: '自动' },
]

const visible = computed(() => themeStore.panelVisible)
</script>

<template>
  <Transition name="panel-pop">
    <div v-if="visible" class="theme-panel">
      <div class="panel-head">
        <div class="title">✨ 外观设置</div>
        <button class="close-btn" @click="themeStore.togglePanel">×</button>
      </div>

      <div class="section-title">明暗模式</div>
      <div class="mode-row">
        <button
          v-for="mode in modes"
          :key="mode.key"
          class="mode-btn"
          :class="{ active: themeStore.colorMode === mode.key }"
          @click="themeStore.setColorMode(mode.key)"
        >
          {{ mode.name }}
        </button>
      </div>

      <div class="section-title">风格主题</div>
      <button
        v-for="item in themes"
        :key="item.key"
        class="theme-item"
        :class="{ active: themeStore.theme === item.key }"
        @click="themeStore.setTheme(item.key)"
      >
        <span class="preview" :style="{ background: item.preview }" />
        <span class="text-wrap">
          <strong>{{ item.name }}</strong>
          <small>{{ item.desc }}</small>
        </span>
        <span v-if="themeStore.theme === item.key" class="check">✓</span>
      </button>

      <!-- <div class="tip">主题会自动同步到所有设备</div> -->
    </div>
  </Transition>
</template>

<style scoped>
.theme-panel {
  position: fixed;
  left: 250px;
  bottom: 16px;
  width: 280px;
  background: var(--bg-secondary);
  border: 1px solid var(--border);
  border-radius: var(--radius-xl);
  box-shadow: var(--shadow);
  padding: 14px;
  z-index: 1000;
}

.panel-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.title {
  color: var(--text-primary);
  font-weight: 700;
}

.close-btn {
  border: 0;
  width: 28px;
  height: 28px;
  border-radius: 50%;
  background: var(--bg-tertiary);
  color: var(--text-secondary);
  cursor: pointer;
}

.section-title {
  margin-top: 12px;
  margin-bottom: 8px;
  font-size: 12px;
  color: var(--text-secondary);
}

.mode-row {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 6px;
}

.mode-btn {
  height: 32px;
  border-radius: var(--radius-md);
  border: 1px solid var(--border);
  background: var(--bg-card);
  color: var(--text-secondary);
  cursor: pointer;
}

.mode-btn.active {
  background: var(--accent);
  border-color: transparent;
  color: #fff;
}

.theme-item {
  width: 100%;
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  background: var(--bg-card);
  color: var(--text-primary);
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 9px;
  cursor: pointer;
  margin-bottom: 8px;
}

.theme-item.active {
  background: var(--accent-dim);
}

.preview {
  width: 32px;
  height: 32px;
  border-radius: 10px;
}

.text-wrap {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: flex-start;
}

.text-wrap small {
  color: var(--text-secondary);
}

.check {
  color: var(--accent);
  font-weight: 700;
}

.tip {
  font-size: 11px;
  color: var(--text-muted);
  margin-top: 6px;
}

.panel-pop-enter-active,
.panel-pop-leave-active {
  transition: all var(--transition-normal);
  transform-origin: left bottom;
}

.panel-pop-enter-from,
.panel-pop-leave-to {
  transform: scale(0.95);
  opacity: 0;
}
</style>
