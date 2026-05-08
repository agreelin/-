import * as d3 from 'd3'
import { ref } from 'vue'
import { getNoteGraph } from '@/api/note'

export function useNoteGraph(canvasRef, options = {}) {
  const nodes = ref([])
  const edges = ref([])
  const width = ref(0)
  const height = ref(0)

  let ctx = null
  let simulation = null
  let zoomBehavior = null
  let resizeObserver = null
  let transform = d3.zoomIdentity
  let longPressTimer = null
  let pendingLongPress = null
  let dragState = null
  let suppressClick = false

  const colorScale = d3.scaleOrdinal(d3.schemeTableau10)

  function nodeRadius(node) {
    return Math.min(6 + (node.weight || 0) * 2, 24)
  }

  function getFilterResult() {
    const keyword = (options.getKeyword?.() || '').trim().toLowerCase()
    const categorySet = new Set(options.getCategoryIds?.() || [])
    const hasCategoryFilter = categorySet.size > 0

    const visibleNodes = nodes.value.filter((item) => {
      const categoryMatch = hasCategoryFilter ? categorySet.has(item.categoryId) : true
      const keywordMatch = keyword ? item.title?.toLowerCase().includes(keyword) : true
      return categoryMatch && keywordMatch
    })

    const visibleNodeIds = new Set(visibleNodes.map((item) => item.id))
    const visibleEdges = edges.value.filter((item) => {
      const sourceId = typeof item.source === 'object' ? item.source.id : item.source
      const targetId = typeof item.target === 'object' ? item.target.id : item.target
      return visibleNodeIds.has(sourceId) && visibleNodeIds.has(targetId)
    })

    return { visibleNodes, visibleEdges, visibleNodeIds }
  }

  function render() {
    if (!ctx || !canvasRef.value) {
      return
    }
    ctx.clearRect(0, 0, width.value, height.value)

    const { visibleNodes, visibleEdges, visibleNodeIds } = getFilterResult()
    const highlightId = options.getHighlightId?.() || null

    ctx.save()
    ctx.translate(transform.x, transform.y)
    ctx.scale(transform.k, transform.k)

    visibleEdges.forEach((edge) => {
      const source = typeof edge.source === 'object' ? edge.source : nodes.value.find((item) => item.id === edge.source)
      const target = typeof edge.target === 'object' ? edge.target : nodes.value.find((item) => item.id === edge.target)
      if (!source || !target) {
        return
      }
      ctx.beginPath()
      ctx.strokeStyle = 'rgba(255,255,255,0.25)'
      ctx.lineWidth = 1
      ctx.moveTo(source.x || 0, source.y || 0)
      ctx.lineTo(target.x || 0, target.y || 0)
      ctx.stroke()
    })

    visibleNodes.forEach((node) => {
      const radius = nodeRadius(node)
      const selected = node.id === highlightId

      ctx.beginPath()
      ctx.fillStyle = colorScale(node.categoryId || 0)
      ctx.arc(node.x || 0, node.y || 0, radius, 0, Math.PI * 2)
      ctx.fill()

      if (selected) {
        ctx.beginPath()
        ctx.strokeStyle = '#ffffff'
        ctx.lineWidth = 2
        ctx.arc(node.x || 0, node.y || 0, radius + 3, 0, Math.PI * 2)
        ctx.stroke()
      }
    })

    ctx.restore()
    options.onViewportChange?.({
      width: width.value,
      height: height.value,
      transform: { x: transform.x, y: transform.y, k: transform.k },
      nodes: nodes.value,
      edges: edges.value,
      visibleNodeIds,
    })
  }

  function toWorldPoint(screenX, screenY) {
    return {
      x: (screenX - transform.x) / transform.k,
      y: (screenY - transform.y) / transform.k,
    }
  }

  function findNodeByPoint(screenX, screenY) {
    const point = toWorldPoint(screenX, screenY)
    for (let index = nodes.value.length - 1; index >= 0; index -= 1) {
      const node = nodes.value[index]
      const radius = nodeRadius(node)
      const dx = point.x - (node.x || 0)
      const dy = point.y - (node.y || 0)
      if (dx * dx + dy * dy <= radius * radius) {
        return node
      }
    }
    return null
  }

  function getLinkedNodes(rootNode) {
    if (!rootNode) {
      return []
    }
    const linkedIds = new Set([rootNode.id])
    edges.value.forEach((edge) => {
      const sourceId = typeof edge.source === 'object' ? edge.source.id : edge.source
      const targetId = typeof edge.target === 'object' ? edge.target.id : edge.target
      if (sourceId === rootNode.id) {
        linkedIds.add(targetId)
      }
      if (targetId === rootNode.id) {
        linkedIds.add(sourceId)
      }
    })
    return nodes.value.filter((node) => linkedIds.has(node.id))
  }

  function clearLongPressTimer() {
    if (longPressTimer) {
      clearTimeout(longPressTimer)
      longPressTimer = null
    }
    pendingLongPress = null
  }

  function beginLinkedDrag(node, event) {
    const point = toWorldPoint(event.offsetX, event.offsetY)
    const linkedNodes = getLinkedNodes(node)
    dragState = {
      active: true,
      node,
      startPoint: point,
      linkedNodes,
      initialPositions: new Map(linkedNodes.map((item) => [item.id, { x: item.x || 0, y: item.y || 0 }])),
    }
    linkedNodes.forEach((item) => {
      item.fx = item.x
      item.fy = item.y
    })
    simulation?.alphaTarget(0.18).restart()
    canvasRef.value.style.cursor = 'grabbing'
  }

  function moveLinkedDrag(event) {
    if (!dragState?.active) {
      return
    }
    const point = toWorldPoint(event.offsetX, event.offsetY)
    const dx = point.x - dragState.startPoint.x
    const dy = point.y - dragState.startPoint.y
    dragState.linkedNodes.forEach((node) => {
      const initial = dragState.initialPositions.get(node.id)
      node.fx = initial.x + dx
      node.fy = initial.y + dy
      node.x = node.fx
      node.y = node.fy
    })
    render()
  }

  function endLinkedDrag() {
    if (!dragState) {
      return
    }
    suppressClick = true
    dragState.linkedNodes.forEach((node) => {
      node.fx = null
      node.fy = null
    })
    dragState = null
    simulation?.alphaTarget(0)
    canvasRef.value.style.cursor = 'default'
  }

  function centerOnNode(node, scale = null) {
    if (!canvasRef.value || !node) {
      return
    }
    const nextScale = scale || transform.k || 1
    const nextTransform = d3.zoomIdentity
      .translate(width.value / 2 - (node.x || 0) * nextScale, height.value / 2 - (node.y || 0) * nextScale)
      .scale(nextScale)
    d3.select(canvasRef.value).transition().duration(260).call(zoomBehavior.transform, nextTransform)
  }

  function resetView() {
    if (!canvasRef.value) {
      return
    }
    d3.select(canvasRef.value).transition().duration(260).call(zoomBehavior.transform, d3.zoomIdentity)
  }

  function focusByKeyword(keyword) {
    const value = (keyword || '').trim().toLowerCase()
    if (!value) {
      return
    }
    const target = nodes.value.find((item) => item.title?.toLowerCase().includes(value))
    if (target) {
      centerOnNode(target)
      options.onNodeClick?.(target)
    }
  }

  async function loadGraph() {
    const response = await getNoteGraph()
    if (response.code !== 200) {
      return
    }
    const data = response.data || {}
    nodes.value = (data.nodes || []).map((item) => ({ ...item }))
    edges.value = (data.edges || []).map((item) => ({
      ...item,
      source: item.sourceId,
      target: item.targetId,
    }))

    const categories = [...new Set(nodes.value.map((item) => item.categoryId).filter((item) => item != null))]
    options.onLoaded?.({ nodes: nodes.value, edges: edges.value, categories })
    setupSimulation()
    render()
  }

  function setupSimulation() {
    if (simulation) {
      simulation.stop()
    }
    simulation = d3
      .forceSimulation(nodes.value)
      .force('link', d3.forceLink(edges.value).id((item) => item.id).distance(80))
      .force('charge', d3.forceManyBody().strength(-150))
      .force('center', d3.forceCenter(width.value / 2, height.value / 2))
      .force('collide', d3.forceCollide().radius((item) => nodeRadius(item) + 4))
      .on('tick', render)
  }

  function resize() {
    if (!canvasRef.value) {
      return
    }
    const rect = canvasRef.value.getBoundingClientRect()
    width.value = Math.max(1, Math.floor(rect.width))
    height.value = Math.max(1, Math.floor(rect.height))
    canvasRef.value.width = width.value
    canvasRef.value.height = height.value
    if (simulation) {
      simulation.force('center', d3.forceCenter(width.value / 2, height.value / 2))
      simulation.alpha(0.35).restart()
    }
    render()
  }

  function attachInteractions() {
    if (!canvasRef.value) {
      return
    }
    const selection = d3.select(canvasRef.value)

    zoomBehavior = d3
      .zoom()
      .scaleExtent([0.2, 4])
      .filter((event) => event.type !== 'mousedown' || !findNodeByPoint(event.offsetX, event.offsetY))
      .on('zoom', (event) => {
        transform = event.transform
        render()
      })

    selection.call(zoomBehavior)

    canvasRef.value.addEventListener('click', (event) => {
      if (suppressClick) {
        suppressClick = false
        return
      }
      const node = findNodeByPoint(event.offsetX, event.offsetY)
      if (node) {
        options.onNodeClick?.(node)
      }
    })

    canvasRef.value.addEventListener('mousemove', (event) => {
      if (dragState?.active) {
        return
      }
      const node = findNodeByPoint(event.offsetX, event.offsetY)
      canvasRef.value.style.cursor = node ? 'pointer' : 'default'
      options.onHoverChange?.(node, { x: event.clientX, y: event.clientY })
    })

    canvasRef.value.addEventListener('mousedown', (event) => {
      const node = findNodeByPoint(event.offsetX, event.offsetY)
      if (!node) {
        return
      }
      clearLongPressTimer()
      pendingLongPress = { x: event.offsetX, y: event.offsetY }
      longPressTimer = setTimeout(() => beginLinkedDrag(node, event), 420)
    })

    canvasRef.value.addEventListener('mousemove', (event) => {
      if (pendingLongPress && !dragState?.active) {
        const dx = event.offsetX - pendingLongPress.x
        const dy = event.offsetY - pendingLongPress.y
        if (dx * dx + dy * dy > 36) {
          clearLongPressTimer()
        }
      }
      if (dragState?.active) {
        moveLinkedDrag(event)
      }
    })

    canvasRef.value.addEventListener('mouseup', () => {
      clearLongPressTimer()
      endLinkedDrag()
    })

    canvasRef.value.addEventListener('mouseleave', () => {
      clearLongPressTimer()
      endLinkedDrag()
    })
  }

  function init() {
    if (!canvasRef.value) {
      return
    }
    ctx = canvasRef.value.getContext('2d')
    resize()
    attachInteractions()

    resizeObserver = new ResizeObserver(() => resize())
    resizeObserver.observe(canvasRef.value)
    loadGraph()
  }

  function destroy() {
    if (simulation) {
      simulation.stop()
      simulation = null
    }
    resizeObserver?.disconnect()
    resizeObserver = null
    clearLongPressTimer()
    endLinkedDrag()
  }

  return {
    nodes,
    edges,
    init,
    destroy,
    render,
    resetView,
    focusByKeyword,
  }
}
