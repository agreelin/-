<script setup>
const props = defineProps({
  text: {
    type: String,
    default: '',
  },
  streaming: {
    type: Boolean,
    default: false,
  },
})

const displayText = ref('')
let timer = null

watch(
  () => props.text,
  (newText) => {
    clearInterval(timer)
    if (!props.streaming) {
      displayText.value = newText
      return
    }

    if (!newText.startsWith(displayText.value)) {
      displayText.value = ''
    }

    const pending = newText.slice(displayText.value.length)
    let index = 0
    timer = setInterval(() => {
      if (index >= pending.length) {
        clearInterval(timer)
        return
      }
      displayText.value += pending[index]
      index += 1
    }, 30)
  },
  { immediate: true },
)

onBeforeUnmount(() => {
  clearInterval(timer)
})
</script>

<template>
  <span class="stream-text">
    {{ displayText }}
    <span v-if="streaming" class="cursor">|</span>
  </span>
</template>

<style scoped>
.cursor {
  animation: blink 1s steps(1) infinite;
}

@keyframes blink {
  50% {
    opacity: 0;
  }
}
</style>
