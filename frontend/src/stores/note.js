import { defineStore } from 'pinia'
import { ref } from 'vue'

export const useNoteStore = defineStore('note', () => {
  const currentNote = ref(null)
  const noteList = ref([])

  return {
    currentNote,
    noteList,
  }
})
