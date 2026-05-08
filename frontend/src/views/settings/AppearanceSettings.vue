<script setup>
import { useThemeStore } from '@/stores/theme'

const themeStore = useThemeStore()

const themes = [
  { key: 'warm', name: '温暖人文', desc: '深棕底色，橙色点缀' },
  { key: 'minimal', name: '极简主义', desc: '高对比黑白风格' },
  { key: 'dark-tech', name: '暗夜科技', desc: '冷感深色与亮橙' },
  { key: 'forest', name: '自然森林', desc: '低饱和绿色氛围' },
  { key: 'ocean', name: '清新海洋', desc: '蓝调沉浸阅读感' },
]

const colorModes = [
  { key: 'light', name: '明亮' },
  { key: 'dark', name: '深色' },
  { key: 'auto', name: '自动' },
]
</script>

<template>
  <section class="appearance-settings">
    <header>
      <h3>外观设置</h3>
      <p>切换主题和明暗模式，效果会自动保存并立即生效。</p>
    </header>

    <div class="mode-row">
      <button
        v-for="item in colorModes"
        :key="item.key"
        class="mode-btn"
        :class="{ active: themeStore.colorMode === item.key }"
        @click="themeStore.setColorMode(item.key)"
      >
        {{ item.name }}
      </button>
    </div>

    <div class="theme-grid">
      <article
        v-for="item in themes"
        :key="item.key"
        class="theme-card"
        :class="{ active: themeStore.theme === item.key }"
        @click="themeStore.setTheme(item.key)"
      >
        <div class="preview" :data-theme-key="item.key" />
        <h4>{{ item.name }}</h4>
        <p>{{ item.desc }}</p>
      </article>
    </div>
  </section>
</template>

<style scoped>
.appearance-settings {
  display: grid;
  gap: 16px;
}

header p {
  margin-top: 4px;
  color: var(--text-secondary);
}

.mode-row {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 10px;
}

.mode-btn {
  height: 36px;
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-tertiary);
  color: var(--text-secondary);
  cursor: pointer;
}

.mode-btn.active {
  background: var(--accent);
  color: #fff;
  border-color: transparent;
}

.theme-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
}

.theme-card {
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  background: var(--bg-secondary);
  padding: 12px;
  cursor: pointer;
  display: grid;
  gap: 8px;
}

.theme-card.active {
  border-color: var(--accent);
  background: var(--accent-dim);
}

.preview {
  width: 100%;
  height: 56px;
  border-radius: var(--radius-md);
}

.preview[data-theme-key='warm'] {
  background: linear-gradient(120deg, #1e1a16, #e8834a);
}

.preview[data-theme-key='minimal'] {
  background: linear-gradient(120deg, #f5f5f5, #1a1a1a);
}

.preview[data-theme-key='dark-tech'] {
  background: linear-gradient(120deg, #141418, #ff6b35);
}

.preview[data-theme-key='forest'] {
  background: linear-gradient(120deg, #1a2318, #5daa6f);
}

.preview[data-theme-key='ocean'] {
  background: linear-gradient(120deg, #101d2e, #38b2d8);
}

.theme-card p {
  color: var(--text-secondary);
  font-size: 13px;
}

@media (max-width: 900px) {
  .theme-grid {
    grid-template-columns: 1fr;
  }
}
</style>
