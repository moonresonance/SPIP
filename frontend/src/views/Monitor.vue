<template>
  <div class="page-wrap">
    <div class="page-header">
      <span class="page-title-text">设备实时数据监控</span>
      <el-button type="primary" plain size="small" @click="refresh">
        <el-icon><Refresh /></el-icon> 刷新
      </el-button>
    </div>
    <el-row :gutter="16">
      <el-col :span="6" v-for="d in latestData" :key="d.deviceId">
        <div class="pm-card device-card">
          <div class="dev-name">{{ d.deviceName || `设备 #${d.deviceId}` }}</div>
          <div class="dev-metrics">
            <div class="metric"><span class="m-label">A相电压</span><span class="m-val">{{ d.voltageA ?? '--' }} V</span></div>
            <div class="metric"><span class="m-label">A相电流</span><span class="m-val">{{ d.currentA ?? '--' }} A</span></div>
            <div class="metric"><span class="m-label">有功功率</span><span class="m-val" style="color:#00d4ff">{{ d.activePower ?? '--' }} kW</span></div>
            <div class="metric"><span class="m-label">功率因数</span><span class="m-val">{{ d.powerFactor ?? '--' }}</span></div>
            <div class="metric"><span class="m-label">频率</span><span class="m-val">{{ d.frequency ?? '--' }} Hz</span></div>
            <div class="metric"><span class="m-label">温度</span><span class="m-val" :style="{ color: (d.temperature > 60) ? '#ff4d4f' : '#52c41a' }">{{ d.temperature ?? '--' }} °C</span></div>
          </div>
          <div class="dev-time">采集时间: {{ d.collectTime?.substring(0,19) }}</div>
        </div>
      </el-col>
    </el-row>

    <div class="pm-card chart-card" style="margin-top:16px">
      <div class="card-title">设备历史数据查询</div>
      <el-row :gutter="12" style="margin-bottom:12px">
        <el-col :span="6">
          <el-select v-model="queryForm.deviceId" placeholder="选择设备" clearable>
            <el-option v-for="d in deviceList" :key="d.id" :label="d.deviceName" :value="d.id" />
          </el-select>
        </el-col>
        <el-col :span="10">
          <el-date-picker v-model="queryForm.timeRange" type="datetimerange" start-placeholder="开始时间" end-placeholder="结束时间" format="YYYY-MM-DD HH:mm:ss" value-format="YYYY-MM-DD HH:mm:ss" style="width:100%" />
        </el-col>
        <el-col :span="4">
          <el-button type="primary" @click="queryHistory">查询</el-button>
        </el-col>
      </el-row>
      <div ref="historyChartEl" style="height:300px"></div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import * as echarts from 'echarts'
import { getLatestAll, getHistory } from '@/api/monitor'
import { getDeviceList } from '@/api/device'

const latestData = ref([])
const deviceList  = ref([])
const historyChartEl = ref()
let hChart, timer
const queryForm = ref({ deviceId: null, timeRange: [] })

async function refresh() {
  try {
    const res = await getLatestAll()
    latestData.value = res.data || []
  } catch {}
}

async function queryHistory() {
  if (!queryForm.value.deviceId || !queryForm.value.timeRange?.length) return
  const [start, end] = queryForm.value.timeRange
  const res = await getHistory(queryForm.value.deviceId, { startTime: start, endTime: end })
  const rows = res.data || []
  if (!hChart) hChart = echarts.init(historyChartEl.value)
  hChart.setOption({
    backgroundColor: 'transparent',
    tooltip: { trigger: 'axis' },
    legend: { data: ['有功功率(kW)', 'A相电流(A)'], textStyle: { color: 'rgba(232,240,254,0.6)' } },
    grid: { left: 50, right: 20, top: 40, bottom: 30 },
    xAxis: { type: 'category', data: rows.map(r => r.collectTime?.substring(11,16)), axisLabel: { color: 'rgba(232,240,254,0.5)' }, axisLine: { lineStyle: { color: 'rgba(232,240,254,0.2)' } } },
    yAxis: [
      { type: 'value', name: 'kW', nameTextStyle: { color: 'rgba(232,240,254,0.4)' }, axisLabel: { color: 'rgba(232,240,254,0.5)' }, splitLine: { lineStyle: { color: 'rgba(232,240,254,0.05)' } } },
      { type: 'value', name: 'A',  nameTextStyle: { color: 'rgba(232,240,254,0.4)' }, axisLabel: { color: 'rgba(232,240,254,0.5)' } }
    ],
    series: [
      { name: '有功功率(kW)', type: 'line', data: rows.map(r => r.activePower), smooth: true, lineStyle: { color: '#00d4ff' }, itemStyle: { color: '#00d4ff' } },
      { name: 'A相电流(A)',   type: 'line', data: rows.map(r => r.currentA), smooth: true, yAxisIndex: 1, lineStyle: { color: '#52c41a' }, itemStyle: { color: '#52c41a' } }
    ]
  })
}

onMounted(async () => {
  await refresh()
  const res2 = await getDeviceList()
  deviceList.value = res2.data || []
  timer = setInterval(refresh, 5000)
})

onUnmounted(() => {
  if (timer) clearInterval(timer)
})
</script>

<style scoped>
.page-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 20px; }
.page-title-text { font-size: 18px; font-weight: 600; color: #e8f0fe; }
.device-card { padding: 16px; }
.dev-name { font-size: 14px; font-weight: 600; color: #00d4ff; margin-bottom: 12px; border-bottom: 1px solid rgba(0,212,255,0.2); padding-bottom: 8px; }
.dev-metrics { display: grid; grid-template-columns: 1fr 1fr; gap: 8px; }
.metric { display: flex; flex-direction: column; }
.m-label { font-size: 11px; color: rgba(232,240,254,0.4); }
.m-val   { font-size: 15px; font-weight: 600; color: #e8f0fe; }
.dev-time { font-size: 11px; color: rgba(232,240,254,0.3); margin-top: 10px; }
.chart-card { } .card-title { font-size: 15px; font-weight: 600; margin-bottom: 12px; }
</style>
