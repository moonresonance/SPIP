<template>
  <div class="dashboard-wrap">
    <!-- 标题栏 -->
    <div class="dash-header">
      <h2 class="gradient-text">⚡ 智能配电监控中心</h2>
      <span class="dash-time">{{ currentTime }}</span>
    </div>

    <!-- KPI 卡片 -->
    <el-row :gutter="16" class="kpi-row">
      <el-col :span="6" v-for="kpi in kpiCards" :key="kpi.label">
        <div class="pm-card kpi-card">
          <div class="kpi-icon" :style="{ color: kpi.color, background: kpi.bg }">
            <el-icon :size="28"><component :is="kpi.icon" /></el-icon>
          </div>
          <div class="kpi-info">
            <div class="kpi-value" :style="{ color: kpi.color }">{{ kpi.value }}</div>
            <div class="kpi-label">{{ kpi.label }}</div>
          </div>
        </div>
      </el-col>
    </el-row>

    <!-- 图表区域 -->
    <el-row :gutter="16" style="margin-top:16px">
      <!-- 负荷趋势 -->
      <el-col :span="16">
        <div class="pm-card chart-card">
          <div class="card-title">实时负荷趋势 (kW)</div>
          <div ref="loadChartEl" class="chart-box"></div>
        </div>
      </el-col>
      <!-- 设备状态 -->
      <el-col :span="8">
        <div class="pm-card chart-card">
          <div class="card-title">设备运行状态</div>
          <div ref="deviceChartEl" class="chart-box"></div>
        </div>
      </el-col>
    </el-row>

    <el-row :gutter="16" style="margin-top:16px">
      <!-- 告警统计 -->
      <el-col :span="8">
        <div class="pm-card chart-card">
          <div class="card-title">今日告警分布</div>
          <div ref="alarmChartEl" class="chart-box"></div>
        </div>
      </el-col>
      <!-- 最新实时数据 -->
      <el-col :span="16">
        <div class="pm-card chart-card">
          <div class="card-title">设备实时数据</div>
          <el-table :data="latestData" size="small" style="width:100%">
            <el-table-column prop="deviceName"    label="设备名称"  width="150" />
            <el-table-column prop="voltageA"      label="A相电压(V)" />
            <el-table-column prop="currentA"      label="A相电流(A)" />
            <el-table-column prop="activePower"   label="有功功率(kW)" />
            <el-table-column prop="powerFactor"   label="功率因数" />
            <el-table-column prop="frequency"     label="频率(Hz)" />
            <el-table-column label="采集时间">
              <template #default="{ row }">
                {{ row.collectTime?.substring(0,19) }}
              </template>
            </el-table-column>
          </el-table>
        </div>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import * as echarts from 'echarts'
import { getOverview } from '@/api/analysis'
import { getLatestAll } from '@/api/monitor'
import dayjs from 'dayjs'

const currentTime = ref(dayjs().format('YYYY-MM-DD HH:mm:ss'))
const loadChartEl   = ref()
const deviceChartEl = ref()
const alarmChartEl  = ref()
let loadChart, deviceChart, alarmChart, timer, timeTimer, simTimer
let loadChartX = []
let loadChartY = []

const kpiCards = ref([
  { label: '在线设备',   value: '--', icon: 'Monitor',    color: '#00d4ff', bg: 'rgba(0,212,255,0.1)' },
  { label: '未处理告警', value: '--', icon: 'Bell',       color: '#ff4d4f', bg: 'rgba(255,77,79,0.1)' },
  { label: '今日用电(kWh)', value: '--', icon: 'Lightning', color: '#52c41a', bg: 'rgba(82,196,26,0.1)' },
  { label: '故障设备',   value: '--', icon: 'Warning',    color: '#faad14', bg: 'rgba(250,173,20,0.1)' },
])
const latestData = ref([])

async function fetchData() {
  try {
    const res = await getOverview()
    const d = res.data
    kpiCards.value[0].value = `${d.runningDevices || 0} / ${d.totalDevices || 0}`
    kpiCards.value[1].value = d.unhandledAlarms || 0
    kpiCards.value[2].value = (d.todayEnergy || 0).toFixed(1)
    kpiCards.value[3].value = d.faultDevices || 0
    latestData.value = d.latestData || []
    updateAlarmChart(d.todayAlarmsByLevel || [])
    updateDeviceChart({
      running: d.runningDevices || 0,
      maintenance: d.maintenanceDevices || 0,
      fault: d.faultDevices || 0,
      stopped: (d.totalDevices - d.runningDevices - d.maintenanceDevices - d.faultDevices) || 0
    })
  } catch {}
}

function initLoadChart() {
  loadChart = echarts.init(loadChartEl.value)
  const now = dayjs()
  loadChartX = Array.from({length: 12}, (_, i) => now.subtract(11-i, 'minute').format('HH:mm'))
  loadChartY = Array.from({length: 12}, () => +(50 + Math.random() * 30).toFixed(1))
  loadChart.setOption({
    backgroundColor: 'transparent',
    tooltip: { trigger: 'axis', axisPointer: { type: 'cross' } },
    grid: { top: 20, left: 40, right: 20, bottom: 30 },
    xAxis: { type: 'category', data: loadChartX, axisLine: { lineStyle: { color: 'rgba(232,240,254,0.2)' } }, axisLabel: { color: 'rgba(232,240,254,0.5)' } },
    yAxis: { type: 'value', axisLine: { lineStyle: { color: 'rgba(232,240,254,0.2)' } }, axisLabel: { color: 'rgba(232,240,254,0.5)' }, splitLine: { lineStyle: { color: 'rgba(232,240,254,0.05)' } } },
    series: [{
      type: 'line', data: loadChartY, smooth: true,
      lineStyle: { color: '#00d4ff', width: 2 },
      areaStyle: { color: { type: 'linear', x: 0, y: 0, x2: 0, y2: 1, colorStops: [{ offset: 0, color: 'rgba(0,212,255,0.3)' }, { offset: 1, color: 'rgba(0,212,255,0)' }] } },
      symbol: 'circle', symbolSize: 4, itemStyle: { color: '#00d4ff' }
    }]
  })
}

function updateDeviceChart(d) {
  if (!deviceChart) deviceChart = echarts.init(deviceChartEl.value)
  const allData = [
    { value: d.running,     name: '运行', itemStyle: { color: '#52c41a' } },
    { value: d.maintenance, name: '检修', itemStyle: { color: '#faad14' } },
    { value: d.fault,       name: '故障', itemStyle: { color: '#ff4d4f' } },
    { value: d.stopped,     name: '停运', itemStyle: { color: '#666' } },
  ]
  const data = allData.filter(item => item.value > 0)
  deviceChart.setOption({
    backgroundColor: 'transparent',
    tooltip: { trigger: 'item', formatter: '{b}: {c} 台 ({d}%)' },
    legend: { bottom: 0, textStyle: { color: 'rgba(232,240,254,0.6)' } },
    series: [{
      type: 'pie', radius: ['40%', '65%'], center: ['50%', '45%'],
      data,
      label: {
        color: '#e8f0fe',
        formatter: '{b}\n{c}台',
      },
      minShowLabelAngle: 5
    }]
  })
}

function updateAlarmChart(stats) {
  if (!alarmChart) alarmChart = echarts.init(alarmChartEl.value)
  const levelNames = { 1: '提示', 2: '一般', 3: '严重', 4: '紧急' }
  const colors = ['#91d5ff', '#faad14', '#ff7a45', '#ff4d4f']
  const allData = [1,2,3,4].map(l => ({
    value: stats.find(s => s.alarm_level == l)?.count || 0,
    name: levelNames[l], itemStyle: { color: colors[l-1] }
  }))
  const data = allData.filter(item => item.value > 0)
  alarmChart.setOption({
    backgroundColor: 'transparent',
    tooltip: { trigger: 'item', formatter: '{b}: {c} 条 ({d}%)' },
    legend: { bottom: 0, textStyle: { color: 'rgba(232,240,254,0.6)' } },
    series: [{
      type: 'pie', radius: '60%', center: ['50%', '45%'], data,
      label: {
        color: '#e8f0fe',
        formatter: '{b}\n{c}条',
      },
      minShowLabelAngle: 5
    }]
  })
}

onMounted(async () => {
  initLoadChart()
  await fetchData()
  // 5秒定时轮询后端接口，此时后端已是从 Redis 缓存极速读取，不会给数据库造成压力
  timer = setInterval(fetchData, 5000)
  timeTimer = setInterval(() => { currentTime.value = dayjs().format('YYYY-MM-DD HH:mm:ss') }, 1000)
  window.addEventListener('resize', () => { loadChart?.resize(); deviceChart?.resize(); alarmChart?.resize() })
})
onUnmounted(() => { clearInterval(timer); clearInterval(timeTimer) })
</script>

<style scoped>
.dashboard-wrap { color: #e8f0fe; }
.dash-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 20px; }
.dash-header h2 { font-size: 22px; font-weight: 700; }
.dash-time { font-size: 14px; color: rgba(232,240,254,0.5); font-family: monospace; }
.kpi-row { margin-bottom: 0; }
.kpi-card { display: flex; align-items: center; gap: 16px; }
.kpi-icon { width: 56px; height: 56px; border-radius: 12px; display: flex; align-items: center; justify-content: center; flex-shrink: 0; }
.kpi-value { font-size: 26px; font-weight: 700; line-height: 1; }
.kpi-label { font-size: 13px; color: rgba(232,240,254,0.5); margin-top: 6px; }
.chart-card { }
.card-title { font-size: 15px; font-weight: 600; margin-bottom: 14px; color: rgba(232,240,254,0.85); }
.chart-box { height: 240px; }
</style>
