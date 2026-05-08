import { onBeforeUnmount, onMounted } from 'vue'

export function useKeyboard(handler) {
  function onKeydown(event) {
    handler(event)
  }

  onMounted(() => {
    window.addEventListener('keydown', onKeydown)
  })

  onBeforeUnmount(() => {
    window.removeEventListener('keydown', onKeydown)
  })
}

export function matchesAiShortcut(event, shortcut = 'Ctrl+Space') {
  const normalized = String(shortcut || 'Ctrl+Space')
    .split('+')
    .map((item) => item.trim().toLowerCase())
    .filter(Boolean)

  if (!normalized.length) {
    return false
  }

  const requiresCtrl = normalized.includes('ctrl')
  const requiresShift = normalized.includes('shift')
  const requiresAlt = normalized.includes('alt')
  const requiresMeta = normalized.includes('meta')

  if (event.ctrlKey !== requiresCtrl) return false
  if (event.shiftKey !== requiresShift) return false
  if (event.altKey !== requiresAlt) return false
  if (event.metaKey !== requiresMeta) return false

  const keyToken = normalized.find((item) => !['ctrl', 'shift', 'alt', 'meta'].includes(item))
  if (!keyToken) {
    return false
  }

  const keyMap = {
    space: 'space',
    esc: 'escape',
    up: 'arrowup',
    down: 'arrowdown',
    left: 'arrowleft',
    right: 'arrowright',
  }

  const expectedKey = keyMap[keyToken] || keyToken
  const actualKey = String(event.key || '').toLowerCase()
  return actualKey === expectedKey
}
