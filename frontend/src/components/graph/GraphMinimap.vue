<script setup>
const props = defineProps({
  nodes: {
    type: Array,
    default: () => [],
  },
  edges: {
    type: Array,
    default: () => [],
  },
  viewport: {
    type: Object,
    default: () => ({ width: 1, height: 1, transform: { x: 0, y: 0, k: 1 } }),
  },
})

const canvasRef = ref(null)

function draw() {
  if (!canvasRef.value) {
    return
  }
  const ctx = canvasRef.value.getContext('2d')
  const width = canvasRef.value.width
  const height = canvasRef.value.height

  ctx.clearRect(0, 0, width, height)
  ctx.fillStyle = 'rgba(0,0,0,0.25)'
  ctx.fillRect(0, 0, width, height)

  if (!props.nodes.length) {
    return
  }

  const xs = props.nodes.map((item) => item.x || 0)
  const ys = props.nodes.map((item) => item.y || 0)
  const minX = Math.min(...xs)
  const maxX = Math.max(...xs)
  const minY = Math.min(...ys)
  const maxY = Math.max(...ys)

  const graphWidth = Math.max(1, maxX - minX)
  const graphHeight = Math.max(1, maxY - minY)
  const scale = Math.min((width - 8) / graphWidth, (height - 8) / graphHeight)
  const offsetX = (width - graphWidth * scale) / 2
  const offsetY = (height - graphHeight * scale) / 2

  const project = (x, y) => ({
    x: offsetX + (x - minX) * scale,
    y: offsetY + (y - minY) * scale,
  })

  props.edges.forEach((edge) => {
    const source = typeof edge.source === 'object' ? edge.source : props.nodes.find((item) => item.id === edge.source)
    const target = typeof edge.target === 'object' ? edge.target : props.nodes.find((item) => item.id === edge.target)
    if (!source || !target) {
      return
    }
    const start = project(source.x || 0, source.y || 0)
    const end = project(target.x || 0, target.y || 0)
    ctx.beginPath()
    ctx.strokeStyle = 'rgba(255,255,255,0.2)'
    ctx.lineWidth = 1
    ctx.moveTo(start.x, start.y)
    ctx.lineTo(end.x, end.y)
    ctx.stroke()
  })

  props.nodes.forEach((node) => {
    const point = project(node.x || 0, node.y || 0)
    ctx.beginPath()
    ctx.fillStyle = 'rgba(232,131,74,0.75)'
    ctx.arc(point.x, point.y, 2.4, 0, Math.PI * 2)
    ctx.fill()
  })

  const { transform, width: viewWidth, height: viewHeight } = props.viewport
  if (!transform || !viewWidth || !viewHeight) {
    return
  }

  const worldLeft = (-transform.x) / transform.k
  const worldTop = (-transform.y) / transform.k
  const worldRight = worldLeft + viewWidth / transform.k
  const worldBottom = worldTop + viewHeight / transform.k

  const topLeft = project(worldLeft, worldTop)
  const bottomRight = project(worldRight, worldBottom)
  const rectX = Math.min(topLeft.x, bottomRight.x)
  const rectY = Math.min(topLeft.y, bottomRight.y)
  const rectW = Math.max(8, Math.abs(bottomRight.x - topLeft.x))
  const rectH = Math.max(6, Math.abs(bottomRight.y - topLeft.y))

  ctx.fillStyle = 'rgba(232,131,74,0.16)'
  ctx.fillRect(rectX, rectY, rectW, rectH)
  ctx.strokeStyle = 'rgba(232,131,74,0.9)'
  ctx.lineWidth = 1
  ctx.strokeRect(rectX, rectY, rectW, rectH)
}

watch(() => [props.nodes, props.edges, props.viewport], draw, { deep: true })
onMounted(draw)
</script>

<template>
  <div class="minimap-wrap">
    <canvas ref="canvasRef" class="minimap" width="180" height="132" />
  </div>
</template>

<style scoped>
.minimap-wrap {
  width: 180px;
  height: 132px;
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  overflow: hidden;
  background: color-mix(in srgb, var(--bg-secondary) 86%, #000);
}

.minimap {
  width: 100%;
  height: 100%;
  display: block;
}

@media (max-width: 860px) {
  .minimap-wrap {
    width: 140px;
    height: 104px;
  }
}
</style>
