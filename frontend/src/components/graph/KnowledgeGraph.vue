<script setup>
import { useNoteGraph } from '@/composables/useNoteGraph'

const props = defineProps({
  keyword: {
    type: String,
    default: '',
  },
  activeCategoryIds: {
    type: Array,
    default: () => [],
  },
  highlightNodeId: {
    type: [Number, String],
    default: null,
  },
})

const emit = defineEmits(['node-click', 'graph-loaded', 'viewport-change'])

const canvasRef = ref(null)
const hover = reactive({ visible: false, title: '', x: 0, y: 0 })

const graph = useNoteGraph(canvasRef, {
  getKeyword: () => props.keyword,
  getCategoryIds: () => props.activeCategoryIds,
  getHighlightId: () => props.highlightNodeId,
  onNodeClick: (node) => emit('node-click', node),
  onLoaded: (payload) => emit('graph-loaded', payload),
  onViewportChange: (payload) => emit('viewport-change', payload),
  onHoverChange: (node, position) => {
    if (!node) {
      hover.visible = false
      return
    }
    hover.visible = true
    hover.title = node.title
    hover.x = position.x
    hover.y = position.y
  },
})

watch(
  () => [props.keyword, props.activeCategoryIds.join(','), props.highlightNodeId],
  () => {
    graph.render()
    if (props.keyword) {
      graph.focusByKeyword(props.keyword)
    }
  },
)

onMounted(graph.init)
onBeforeUnmount(graph.destroy)

defineExpose({
  resetView: graph.resetView,
  focusByKeyword: graph.focusByKeyword,
})
</script>

<template>
  <div class="graph-shell">
    <canvas ref="canvasRef" class="graph-canvas" />
    <div v-if="hover.visible" class="tooltip" :style="{ left: `${hover.x + 12}px`, top: `${hover.y + 12}px` }">
      {{ hover.title }}
    </div>
  </div>
</template>

<style scoped>
.graph-shell {
  position: relative;
  width: 100%;
  height: 100%;
}

.graph-canvas {
  width: 100%;
  height: 100%;
  display: block;
  background: radial-gradient(circle at center, color-mix(in srgb, var(--bg-secondary) 92%, #000), var(--bg-primary));
}

.tooltip {
  position: fixed;
  z-index: 20;
  pointer-events: none;
  padding: 6px 10px;
  border-radius: var(--radius-md);
  background: color-mix(in srgb, var(--bg-secondary) 92%, #000);
  border: 1px solid var(--border);
  color: var(--text-primary);
  font-size: 12px;
}
</style>

