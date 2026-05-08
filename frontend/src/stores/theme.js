import { defineStore } from 'pinia'
import { ref, computed } from 'vue'

export const useThemeStore = defineStore('theme', () => {
  const theme = ref('warm')
  const colorMode = ref('auto')
  const panelVisible = ref(false)

  const systemDarkQuery = window.matchMedia('(prefers-color-scheme: dark)')

  const isDark = computed(() => {
    if (colorMode.value === 'dark') {
      return true
    }
    if (colorMode.value === 'light') {
      return false
    }
    return systemDarkQuery.matches
  })

  function applyTheme() {
    document.documentElement.setAttribute('data-theme', theme.value)
    document.documentElement.classList.toggle('dark', isDark.value)
  }

  function saveTheme() {
    localStorage.setItem(
      'xueji_theme',
      JSON.stringify({
        theme: theme.value,
        colorMode: colorMode.value,
      }),
    )
  }

  function setTheme(value) {
    theme.value = value
    applyTheme()
    saveTheme()
  }

  function setColorMode(value) {
    colorMode.value = value
    applyTheme()
    saveTheme()
  }

  function initTheme() {
    const cached = localStorage.getItem('xueji_theme')
    if (cached) {
      try {
        const parsed = JSON.parse(cached)
        theme.value = parsed.theme || 'warm'
        colorMode.value = parsed.colorMode || 'auto'
      } catch (error) {
        theme.value = 'warm'
        colorMode.value = 'auto'
      }
    }
    applyTheme()
    systemDarkQuery.addEventListener('change', () => {
      if (colorMode.value === 'auto') {
        applyTheme()
      }
    })
  }

  function togglePanel() {
    panelVisible.value = !panelVisible.value
  }

  return {
    theme,
    colorMode,
    panelVisible,
    isDark,
    setTheme,
    setColorMode,
    initTheme,
    togglePanel,
  }
})
