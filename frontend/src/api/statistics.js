import request from './request'

export function getOverview() {
  return request.get('/api/statistics/overview')
}

export function getHeatmap(year) {
  return request.get('/api/statistics/heatmap', { params: { year } })
}

export function getTrend(days = 30) {
  return request.get('/api/statistics/trend', { params: { days } })
}
