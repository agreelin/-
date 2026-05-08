import { defineStore } from 'pinia'
import { ref } from 'vue'

export const useCategoryStore = defineStore('category', () => {
  const categoryTree = ref([])

  return {
    categoryTree,
  }
})
