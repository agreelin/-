<script setup>
import * as echarts from 'echarts'

const props = defineProps({
  data: {
    type: Array,
    default: () => [],
  },
})

const chartRef = ref(null)
let chartInstance = null

const normalizedData = computed(() => {
  return (props.data || [])
    .filter((item) => item && item.date)
    .map((item) => ({
      date: item.date,
      count: Number(item.count || 0),
    }))
})

function renderChart() {
  if (!chartRef.value) {
    return
  }
  if (!chartInstance) {
    chartInstance = echarts.init(chartRef.value)
  }

  const xData = normalizedData.value.map((item) => item.date)
  const yData = normalizedData.value.map((item) => item.count)

  chartInstance.setOption({
    grid: { left: 26, right: 12, top: 20, bottom: 20 },
    xAxis: {
      type: 'category',
      data: xData,
      axisLabel: { color: '#a89880', fontSize: 11 },
      axisLine: { lineStyle: { color: 'rgba(255,255,255,0.08)' } },
    },
    yAxis: {
      type: 'value',
      axisLabel: { color: '#a89880', fontSize: 11 },
      splitLine: { lineStyle: { color: 'rgba(255,255,255,0.06)' } },
    },
    tooltip: { trigger: 'axis' },
    series: [
      {
        type: 'line',
        data: yData,
        smooth: true,
        showSymbol: false,
        lineStyle: { color: '#e8834a', width: 2 },
        areaStyle: { color: 'rgba(232,131,74,0.18)' },
      },
    ],
  })
}

function handleResize() {
  chartInstance?.resize()
}

onMounted(() => {
  renderChart()
  window.addEventListener('resize', handleResize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  chartInstance?.dispose()
  chartInstance = null
})

watch(
  () => normalizedData.value,
  () => renderChart(),
  { deep: true },
)
</script>

<template>
  <div class="trend-wrap">
    <div ref="chartRef" class="chart-dom" />
    <p v-if="normalizedData.length === 0" class="empty-tip">暂无趋势数据</p>
  </div>
</template>

<style scoped>
.trend-wrap {
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  padding: 8px;
}

.chart-dom {
  height: 220px;
}

.empty-tip {
  margin-top: -120px;
  text-align: center;
  color: var(--text-muted);
}
</style>
