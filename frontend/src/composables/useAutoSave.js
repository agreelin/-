import { ref } from 'vue'
import { debounce } from '@/utils/debounce'

export function useAutoSave(saveHandler, delay = 3000) {
  const saveStatus = ref('idle')
  let savingPromise = null

  async function runSave() {
    if (savingPromise) {
      return savingPromise
    }
    saveStatus.value = 'saving'
    savingPromise = (async () => {
      await saveHandler()
      saveStatus.value = 'saved'
      setTimeout(() => {
        if (saveStatus.value === 'saved') {
          saveStatus.value = 'idle'
        }
      }, 1200)
    })()
    try {
      await savingPromise
    } catch {
      saveStatus.value = 'error'
    } finally {
      savingPromise = null
    }
  }

  const triggerSave = debounce(runSave, delay)

  async function saveImmediately() {
    triggerSave.cancel?.()
    await runSave()
  }

  return {
    saveStatus,
    triggerSave,
    saveImmediately,
  }
}
