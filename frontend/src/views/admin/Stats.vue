<template>
  <div>
    <h3 style="margin-bottom:16px">数据统计大屏</h3>
    <el-row :gutter="16" style="margin-bottom:24px">
      <el-col :span="6" v-for="c in cards" :key="c.label">
        <el-card shadow="hover"><div style="text-align:center"><div style="font-size:28px;font-weight:700;color:#409EFF">{{ c.value }}</div><div style="font-size:13px;color:#909399;margin-top:8px">{{ c.label }}</div></div></el-card>
      </el-col>
    </el-row>
    <el-row :gutter="16">
      <el-col :span="12">
        <el-card header="今日各时段占用"><div ref="hourlyChart" style="height:300px"></div></el-card>
      </el-col>
      <el-col :span="12">
        <el-card header="近7天趋势"><div ref="trendChart" style="height:300px"></div></el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, onMounted, nextTick } from 'vue'
import { statsApi } from '../../api'
import * as echarts from 'echarts'

const cards = ref([
  { label: '总座位', value: 0 }, { label: '可用座位', value: 0 }, { label: '今日预约', value: 0 }, { label: '当前占用', value: 0 }
])
const hourlyChart = ref(null); const trendChart = ref(null)

onMounted(async () => {
  const [ov, hourly, trend] = await Promise.all([statsApi.overview(), statsApi.hourlyOccupancy(), statsApi.dailyTrend(7)])
  if (ov.data) {
    cards.value[0].value = ov.data.totalSeats
    cards.value[1].value = ov.data.activeSeats
    cards.value[2].value = ov.data.todayReservations
    cards.value[3].value = ov.data.currentOccupied
  }
  await nextTick()
  if (hourlyChart.value && hourly.data) {
    const c = echarts.init(hourlyChart.value)
    c.setOption({
      tooltip: { trigger: 'axis' },
      xAxis: { type: 'category', data: hourly.data.map(d => d.hour) },
      yAxis: { type: 'value' },
      series: [{ data: hourly.data.map(d => d.count), type: 'bar', itemStyle: { color: '#409EFF' } }]
    })
  }
  if (trendChart.value && trend.data) {
    const c = echarts.init(trendChart.value)
    c.setOption({
      tooltip: { trigger: 'axis' },
      xAxis: { type: 'category', data: trend.data.map(d => d.date) },
      yAxis: { type: 'value' },
      series: [{ data: trend.data.map(d => d.count), type: 'line', smooth: true, itemStyle: { color: '#67c23a' } }]
    })
  }
})
</script>
