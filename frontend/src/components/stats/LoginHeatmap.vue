<script setup>
const props = defineProps({
  year: {
    type: Number,
    required: true,
  },
  data: {
    type: Array,
    default: () => [],
  },
})

const CELL_SIZE = 11
const GRID_GAP = 5
const weekdayLabels = ['一', '三', '五']
const monthNames = ['1月', '2月', '3月', '4月', '5月', '6月', '7月', '8月', '9月', '10月', '11月', '12月']

const countMap = computed(() => {
  const map = new Map()
  ;(props.data || []).forEach((item) => {
    if (!item?.date) {
      return
    }
    map.set(item.date, Number(item.count || 0))
  })
  return map
})

const days = computed(() => {
  const firstDay = new Date(props.year, 0, 1)
  const lastDay = new Date(props.year, 11, 31)
  const result = []
  const firstWeekday = firstDay.getDay()

  for (let date = new Date(firstDay); date <= lastDay; date.setDate(date.getDate() + 1)) {
    const value = new Date(date)
    const dateKey = `${value.getFullYear()}-${String(value.getMonth() + 1).padStart(2, '0')}-${String(value.getDate()).padStart(2, '0')}`
    const day = value.getDay()
    const weekIndex = Math.floor((Math.floor((value - firstDay) / 86400000) + firstWeekday) / 7)
    result.push({
      dateKey,
      day,
      weekIndex,
      month: value.getMonth(),
      count: countMap.value.get(dateKey) || 0,
    })
  }

  return result
})

const weekCount = computed(() => Math.max(...days.value.map((item) => item.weekIndex), 0) + 1)

const monthColumns = computed(() => {
  const monthStart = new Map()
  for (const item of days.value) {
    if (!monthStart.has(item.month)) {
      monthStart.set(item.month, item.weekIndex)
    }
  }
  return monthNames.map((name, month) => ({ name, week: monthStart.get(month) ?? 0 }))
})

function colorByCount(count) {
  if (count <= 0) return '#2b241d'
  if (count <= 2) return '#5a402e'
  if (count <= 4) return '#7a4f34'
  if (count <= 7) return '#a8623a'
  return '#e8834a'
}

function formatTooltip(item) {
  const weekdayMap = ['周日', '周一', '周二', '周三', '周四', '周五', '周六']
  return `${item.dateKey} ${weekdayMap[item.day]} · ${item.count} 次`
}
</script>

<template>
  <div class="heatmap-wrap">
    <div
      class="month-row"
      :style="{
        gridTemplateColumns: `repeat(${weekCount}, ${CELL_SIZE}px)`,
        columnGap: `${GRID_GAP}px`,
      }"
    >
      <span v-for="item in monthColumns" :key="item.name" class="month-item" :style="{ gridColumnStart: item.week + 1 }">
        {{ item.name }}
      </span>
    </div>

    <div class="grid-row">
      <div class="weekday-col" :style="{ gridTemplateRows: `repeat(7, ${CELL_SIZE}px)`, rowGap: `${GRID_GAP}px` }">
        <span />
        <span>{{ weekdayLabels[0] }}</span>
        <span />
        <span>{{ weekdayLabels[1] }}</span>
        <span />
        <span>{{ weekdayLabels[2] }}</span>
        <span />
      </div>

      <div
        class="cells"
        :style="{
          gridTemplateColumns: `repeat(${weekCount}, ${CELL_SIZE}px)`,
          gridTemplateRows: `repeat(7, ${CELL_SIZE}px)`,
          gap: `${GRID_GAP}px`,
        }"
      >
        <span
          v-for="item in days"
          :key="item.dateKey"
          class="cell"
          :title="formatTooltip(item)"
          :aria-label="formatTooltip(item)"
          :style="{
            gridColumnStart: item.weekIndex + 1,
            gridRowStart: item.day + 1,
            background: colorByCount(item.count),
          }"
        />
      </div>
    </div>

    <div class="legend-row">
      <span>少</span>
      <span v-for="level in 5" :key="level" class="legend-cell" :style="{ background: colorByCount(level - 1 === 0 ? 0 : level * 2) }" />
      <span>多</span>
    </div>
  </div>
</template>

<style scoped>
.heatmap-wrap {
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  padding: 12px;
  overflow-x: auto;
}

.month-row {
  display: grid;
  margin-left: 28px;
  margin-bottom: 8px;
  min-width: fit-content;
}

.month-item {
  color: var(--text-secondary);
  font-size: 11px;
}

.grid-row {
  display: flex;
  gap: 8px;
  min-width: fit-content;
}

.weekday-col {
  display: grid;
  width: 22px;
}

.weekday-col span {
  color: var(--text-muted);
  font-size: 10px;
  line-height: 11px;
}

.cells {
  display: grid;
}

.cell {
  width: 11px;
  height: 11px;
  border-radius: 2px;
  border: 1px solid rgba(255, 255, 255, 0.04);
  cursor: pointer;
}

.legend-row {
  margin-top: 10px;
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 5px;
  color: var(--text-secondary);
  font-size: 11px;
}

.legend-cell {
  width: 11px;
  height: 11px;
  border-radius: 2px;
  border: 1px solid rgba(255, 255, 255, 0.04);
}
</style>

