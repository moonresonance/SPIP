<template>
  <div class="scifi-dashboard">
    <!-- 顶部标题栏 -->
    <header class="scifi-header">
      <div class="header-left">
        <div class="decor-box"></div>
      </div>
      <div class="header-center">
        <h1 class="title">智能电力监控平台</h1>
        <div class="header-line">
          <div class="line-dot"></div><div class="line-dot"></div><div class="line-dot"></div><div class="line-dot"></div><div class="line-dot"></div>
          <div class="slash-line">////////////////</div>
        </div>
      </div>
      <div class="header-right">
        <span class="time-text">{{ currentTime }}</span>
        <div class="decor-corner"></div>
      </div>
    </header>

    <!-- 三栏布局主体 -->
    <div class="scifi-body">
      
      <!-- 左侧栏 (25%) -->
      <aside class="col-left">
        <!-- 面板1: 各类型统计 (替代各类型发电量) -->
        <div class="scifi-panel" style="flex: 1.2;">
          <h3 class="panel-title">核心监控指标</h3>
          <div class="kpi-grid">
            <div class="kpi-item" v-for="kpi in kpiCards" :key="kpi.label">
              <div class="kpi-name"><span class="diamond"></span>{{ kpi.label }}</div>
              <div class="kpi-val" :style="{ color: kpi.color }">
                <span class="num">{{ kpi.value }}</span> <span class="unit">{{ kpi.unit }}</span>
              </div>
            </div>
          </div>
        </div>
        
        <!-- 面板2: 电量使用情况 (趋势柱状图) -->
        <div class="scifi-panel" style="flex: 1.5;">
          <h3 class="panel-title">近30分钟有功功率趋势</h3>
          <div ref="loadChartEl" class="chart-box"></div>
        </div>

        <!-- 面板3: 设备运行情况 -->
        <div class="scifi-panel" style="flex: 1;">
          <h3 class="panel-title">设备运行情况</h3>
          <div class="device-rings-container">
            <div class="ring-item">
              <div ref="ring1El" class="small-ring"></div>
              <div class="ring-stat">
                <div>在线 <span style="color:#00ff88">{{ devStats.running }}</span></div>
                <div>异常 <span style="color:#ffcc00">{{ devStats.fault }}</span></div>
              </div>
            </div>
            <div class="ring-item">
              <div ref="ring2El" class="small-ring"></div>
              <div class="ring-stat">
                <div>检修 <span style="color:#00e5ff">{{ devStats.maintenance }}</span></div>
                <div>停运 <span style="color:#999">{{ devStats.stopped }}</span></div>
              </div>
            </div>
          </div>
        </div>
      </aside>

      <!-- 中间地图栏 (50%) -->
      <main class="col-center">
        <div class="map-container">
          <!-- TODO: 替换为实际的 ECharts 地图 -->
          <div ref="mapChartEl" style="width: 100%; height: 100%;"></div>
        </div>
        <!-- 底部装饰条 -->
        <div class="center-footer">
          <div class="slash-decor">////////////////////////</div>
          <div class="cross-decor">✖</div>
          <div class="line-decor"></div>
        </div>
      </main>

      <!-- 右侧栏 (25%) -->
      <aside class="col-right">

        <!-- 面板5: 电力室设备 (大饼图) -->
        <div class="scifi-panel" style="flex: 1.5;">
          <h3 class="panel-title">设备整体状态</h3>
          <div ref="totalDeviceChartEl" class="chart-box"></div>
        </div>

        <!-- 面板6: 实时监控流水 (滚动表格) -->
        <div class="scifi-panel" style="flex: 1.2; overflow: hidden; display: flex; flex-direction: column;">
          <h3 class="panel-title">实时监控流水</h3>
          <div class="alarm-table-wrapper">
             <table class="scifi-table">
               <thead><tr><th>序号</th><th>设备名</th><th>有功(kW)</th><th>发生时间</th></tr></thead>
               <tbody>
                  <tr v-for="(row, idx) in latestData" :key="idx">
                    <td>{{ idx + 1 }}</td>
                    <td>{{ row.deviceName }}</td>
                    <td :class="{'warn-text': row.activePower > 200, 'safe-text': row.activePower <= 200}">
                      {{ row.activePower != null ? row.activePower.toFixed(1) : "0.0" }}
                    </td>
                    <td>{{ row.collectTime?.substring(11,19) || dayjs().format('HH:mm:ss') }}</td>
                  </tr>
               </tbody>
             </table>
          </div>
        </div>
      </aside>

    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, onUnmounted } from 'vue'
import * as echarts from 'echarts'
import { getOverview, getDashboardTrend } from '@/api/analysis'
import dayjs from 'dayjs'

const currentTime = ref(dayjs().format('YYYY-MM-DD HH:mm:ss'))
let timer, timeTimer

// ECharts DOM
const loadChartEl = ref()
const totalDeviceChartEl = ref()
const mapChartEl = ref()
const ring1El = ref()
const ring2El = ref()

let loadChart, mapChart, totalDeviceChart, ring1Chart, ring2Chart

const kpiCards = ref([
  { label: '在线设备数', value: '--', unit: '台', color: '#00ff88' },
  { label: '今日用电量', value: '--', unit: 'kWh', color: '#00e5ff' },
  { label: '未处理告警', value: '--', unit: '条', color: '#ffcc00' },
  { label: '故障设备数', value: '--', unit: '台', color: '#ff4d4f' },
])
const latestData = ref([])
const devStats = reactive({ running: 0, fault: 0, maintenance: 0, stopped: 0, total: 0 })

// X 轴时间
function build30MinAxis() {
  const now = dayjs()
  return Array.from({ length: 30 }, (_, i) => now.subtract(29 - i, 'minute').format('HH:mm'))
}

// 请求聚合与概览数据
async function fetchData() {
  try {
    const res = await getOverview()
    const d = res.data
    
    devStats.total = d.totalDevices || 0
    devStats.running = d.runningDevices || 0
    devStats.fault = d.faultDevices || 0
    devStats.maintenance = d.maintenanceDevices || 0
    devStats.stopped = (devStats.total - devStats.running - devStats.maintenance - devStats.fault) || 0

    kpiCards.value[0].value = devStats.running
    kpiCards.value[1].value = (d.todayEnergy || 0).toFixed(1)
    kpiCards.value[2].value = d.unhandledAlarms || 0
    kpiCards.value[3].value = devStats.fault

    // 使用最新设备流水数据
    if (d.latestData && d.latestData.length > 0) {
       latestData.value = d.latestData.slice(0, 10)
    }

    updateTotalDeviceChart()
    updateRingCharts()
  } catch {}
}

async function refreshLoadTrend() {
  if (!loadChart) return
  try {
    const res = await getDashboardTrend()
    const rows = res.data || []
    const axesX = build30MinAxis()
    const map = new Map()
    for (const r of rows) {
       let t = (typeof r.ts === 'number' || r.ts instanceof Date) ? dayjs(r.ts) : dayjs(r.ts)
       if (t.isValid()) map.set(t.format('HH:mm'), +(Number(r.total_power || 0)).toFixed(1))
    }
    const seriesData = axesX.map(x => map.get(x) || 0)

    loadChart.setOption({
      xAxis: { data: axesX },
      series: [{ data: seriesData }]
    })
  } catch {}
}

// ---------------- CHART INITS ----------------

function initLoadChart() {
  loadChart = echarts.init(loadChartEl.value)
  const axesX = build30MinAxis()
  loadChart.setOption({
    grid: { top: 30, left: 40, right: 10, bottom: 25 },
    tooltip: { trigger: 'axis', backgroundColor: 'rgba(10,17,40,0.8)', borderColor: '#00e5ff', textStyle:{ color:'#fff' } },
    xAxis: { 
      type: 'category', data: axesX, 
      axisLine: { lineStyle: { color: 'rgba(0,229,255,0.3)' } },
      axisLabel: { color: 'rgba(255,255,255,0.6)', fontSize: 10 }
    },
    yAxis: { 
      type: 'value', 
      splitLine: { lineStyle: { color: 'rgba(0,229,255,0.1)' } },
      axisLabel: { color: 'rgba(255,255,255,0.6)', fontSize: 10 }
    },
    series: [{
      type: 'bar',
      barWidth: '40%',
      itemStyle: {
        color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
          { offset: 0, color: '#00e5ff' },
          { offset: 1, color: 'rgba(0,229,255,0.1)' }
        ])
      },
      data: Array(30).fill(0)
    }]
  })
}

function updateTotalDeviceChart() {
  if (!totalDeviceChart) totalDeviceChart = echarts.init(totalDeviceChartEl.value)
  totalDeviceChart.setOption({
    tooltip: { trigger: 'item' },
    title: {
      text: '监控总数\n\n' + devStats.total,
      left: 'center', top: 'center',
      textStyle: { color: '#fff', fontSize: 14, align: 'center' }
    },
    series: [{
      type: 'pie',
      radius: ['60%', '75%'],
      center: ['50%', '50%'],
      itemStyle: { borderRadius: 4, borderColor: '#0a1128', borderWidth: 2 },
      label: { color: '#00ff88', formatter: '{b}\n{c}' },
      data: [
        { value: devStats.running, name: '在线', itemStyle: { color: '#00ff88'} },
        { value: devStats.maintenance, name: '检修', itemStyle: { color: '#00e5ff'} },
        { value: devStats.fault, name: '异常', itemStyle: { color: '#ffcc00'} },
        { value: devStats.stopped, name: '停运', itemStyle: { color: 'rgba(255,255,255,0.3)'} }
      ]
    }]
  })
}

function updateRingCharts() {
  if (!ring1Chart) ring1Chart = echarts.init(ring1El.value)
  if (!ring2Chart) ring2Chart = echarts.init(ring2El.value)

  const makeRingOpt = (val, total, color, title) => ({
    title: { text: title, left: 'center', top: 'center', textStyle: { color: '#fff', fontSize:12, fontWeight:'normal' } },
    series: [{
      type: 'pie', radius: ['70%', '85%'], hoverAnimation: false, label: {show:false},
      data: [
        { value: val, itemStyle: { color } },
        { value: Math.max(0, total - val), itemStyle: { color: 'rgba(255,255,255,0.1)' } }
      ]
    }]
  })

  ring1Chart.setOption(makeRingOpt(devStats.running, devStats.total, '#00ff88', `设备在线\n\n${Math.round((devStats.running/Math.max(devStats.total,1))*100)}%`))
  ring2Chart.setOption(makeRingOpt(devStats.maintenance + devStats.stopped, devStats.total, '#00e5ff', `离线/维护\n\n${Math.round(((devStats.maintenance+devStats.stopped)/Math.max(devStats.total,1))*100)}%`))
}

function initMapChart() {
  mapChart = echarts.init(mapChartEl.value)
  // 生成一些中心节点和分支节点，模拟真实的拓扑连线
  const scatterData = []
  const linesData = []
  
  // 3 个核心大节点
  const centers = [
    [50, 50], [25, 70], [75, 30]
  ]
  centers.forEach(c => scatterData.push([...c, 40])) // 坐标 + 尺寸

  // 为每个中心节点生成周围的子节点和连线
  centers.forEach((center) => {
    for(let i = 0; i < 8; i++) {
      const angle = Math.random() * Math.PI * 2
      const distance = 15 + Math.random() * 25
      const x = center[0] + Math.cos(angle) * distance
      const y = center[1] + Math.sin(angle) * distance
      
      if(x > 0 && x < 100 && y > 0 && y < 100) {
        scatterData.push([x, y, 10 + Math.random() * 10])
        linesData.push({ coords: [center, [x, y]] })
      }
    }
  })

  // 中心节点之间互相连接
  linesData.push({ coords: [centers[0], centers[1]] })
  linesData.push({ coords: [centers[0], centers[2]] })
  linesData.push({ coords: [centers[1], centers[2]] })

  mapChart.setOption({
    backgroundColor: 'transparent',
    xAxis: { show: false, min: 0, max: 100 },
    yAxis: { show: false, min: 0, max: 100 },
    series: [
      {
        type: 'lines',
        coordinateSystem: 'cartesian2d',
        effect: { show: true, period: 3, trailLength: 0.2, color: '#00e5ff', symbolSize: 4 },
        lineStyle: { color: 'rgba(0, 229, 255, 0.3)', width: 1, curveness: 0.1 },
        zlevel: 1,
        data: linesData
      },
      {
        type: 'effectScatter',
        coordinateSystem: 'cartesian2d',
        symbolSize: (val) => val[2] / 2,
        itemStyle: { color: '#00ff88', shadowBlur: 15, shadowColor: '#00ff88' },
        zlevel: 2,
        data: scatterData
      }
    ]
  })
}

onMounted(async () => {
  initLoadChart()
  initMapChart()
  
  await fetchData()
  await refreshLoadTrend()
  
  timer = setInterval(async () => {
    await fetchData()
    await refreshLoadTrend()
  }, 30000)
  timeTimer = setInterval(() => { currentTime.value = dayjs().format('YYYY-MM-DD HH:mm:ss') }, 1000)

  window.addEventListener('resize', () => {
    loadChart?.resize(); totalDeviceChart?.resize(); mapChart?.resize(); ring1Chart?.resize(); ring2Chart?.resize();
  })
})

onUnmounted(() => { clearInterval(timer); clearInterval(timeTimer) })
</script>

<style scoped>
/* 全局变量和字体 */
@import url('https://fonts.googleapis.com/css2?family=Orbitron:wght@400;700&display=swap');

.scifi-dashboard {
  background-color: #050a15;
  background-image: 
    radial-gradient(circle at 50% 50%, rgba(0, 229, 255, 0.05) 0%, transparent 60%),
    linear-gradient(0deg, rgba(0,255,136,0.03) 1px, transparent 1px),
    linear-gradient(90deg, rgba(0,255,136,0.03) 1px, transparent 1px);
  background-size: 100% 100%, 30px 30px, 30px 30px;
  color: #fff;
  min-height: calc(100vh - 40px);
  padding: 10px 20px 20px;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  position: relative;
  /* 加入全局边框光晕效果 */
  box-sizing: border-box;
}

/* 顶部 Header */
.scifi-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  height: 60px;
  margin-bottom: 15px;
  position: relative;
}
.header-center { text-align: center; position: relative; }
.title {
  font-size: 26px;
  font-weight: bold;
  letter-spacing: 4px;
  margin: 0;
  color: #fff;
  text-shadow: 0 0 10px rgba(0,255,136,0.8);
}
.header-line { display:flex; justify-content:center; align-items:center; gap:4px; margin-top:2px; }
.line-dot { width:12px; height:4px; background:#00ff88; }
.slash-line { color: rgba(255,255,255,0.2); font-size: 10px; letter-spacing: 2px; margin-left:10px; }

.header-right { 
  display: flex; flex-direction: column; align-items: flex-end; 
}
.time-text { font-family: 'Orbitron', monospace; font-size: 18px; color: #00e5ff; letter-spacing: 1px; }
.decor-corner {
  width: 40px; height: 10px;
  border-top: 2px solid #00ff88; border-right: 2px solid #00ff88; margin-top: 5px;
}
.header-left .decor-box { width: 14px; height: 14px; background: rgba(0,255,136,0.2); border: 1px solid #00ff88; box-shadow: 0 0 8px #00ff88; }


/* 三栏布局 */
.scifi-body {
  display: flex;
  flex: 1;
  gap: 20px;
}
.col-left, .col-right {
  width: 26%;
  display: flex;
  flex-direction: column;
  gap: 15px;
}
.col-center {
  flex: 1;
  position: relative;
  border: 1px solid rgba(0,229,255,0.15);
  box-shadow: inset 0 0 40px rgba(0,229,255,0.05);
  border-radius: 8px;
  display: flex;
  flex-direction: column;
}

/* 独立 Panel 统一样式 */
.scifi-panel {
  background: rgba(10, 17, 40, 0.4);
  border: 1px solid rgba(0, 229, 255, 0.3);
  position: relative;
  padding: 15px;
  display: flex;
  flex-direction: column;
  box-shadow: inset 0 0 20px rgba(0, 0, 0, 0.5);
}
/* 边角装饰 */
.scifi-panel::before {
  content: ''; position: absolute; top: -1px; left: -1px; width: 10px; height: 10px;
  border-top: 2px solid #00ff88; border-left: 2px solid #00ff88;
}
.scifi-panel::after {
  content: ''; position: absolute; bottom: -1px; right: -1px; width: 10px; height: 10px;
  border-bottom: 2px solid #00ff88; border-right: 2px solid #00ff88;
}

.panel-title {
  font-size: 14px; color: #fff; margin: 0 0 10px 0; font-weight: normal; 
  display: flex; align-items: center; text-shadow: 0 0 5px rgba(255,255,255,0.5);
}
.panel-title::before { content: '《'; color: #00ff88; margin-right: 6px; font-weight: bold; }

.chart-box { flex: 1; width: 100%; min-height: 0; }

/* 左侧 KPI */
.kpi-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 10px; flex: 1; align-content: center; }
.kpi-item { padding: 10px; background: rgba(0,0,0,0.3); border-left: 2px solid rgba(0,229,255,0.5); }
.kpi-name { font-size: 12px; color: #ccc; margin-bottom: 5px; display: flex; align-items: center; gap: 6px; }
.diamond { width: 6px; height: 6px; background: #00ff88; transform: rotate(45deg); display: inline-block; }
.kpi-val .num { font-size: 22px; font-weight: bold; font-family: 'Orbitron', sans-serif; }
.kpi-val .unit { font-size: 10px; opacity: 0.6; }

/* 左下 Device Rings */
.device-rings-container { display: flex; justify-content: space-around; flex: 1; align-items: center;}
.ring-item { position: relative; width: 45%; display: flex; flex-direction: column; align-items: center;}
.small-ring { width: 100px; height: 100px; }
.ring-stat { display: flex; justify-content: space-between; width: 100%; font-size: 12px; margin-top: 5px; color:#aaa; }

/* 中间地图装饰 */
.map-container { flex: 1; position: relative; }
.center-footer { 
  height: 20px; display: flex; justify-content: space-between; align-items: center; 
  padding: 0 20px; opacity: 0.6; color: #00ff88; font-size: 12px; 
}

/* 右上 Camera Grid (已移除) */

/* 右下 Alarms Table */
.alarm-table-wrapper { flex: 1; overflow-y: auto; margin-top: 5px;}
.alarm-table-wrapper::-webkit-scrollbar { width: 4px; }
.alarm-table-wrapper::-webkit-scrollbar-thumb { background: rgba(0,229,255,0.5); }
.scifi-table { width: 100%; border-collapse: collapse; font-size: 12px; text-align: left;}
.scifi-table th { color: rgba(255,255,255,0.4); font-weight: normal; padding: 6px 4px; border-bottom: 1px solid rgba(0,229,255,0.2); }
.scifi-table td { padding: 6px 4px; border-bottom: 1px dashed rgba(255,255,255,0.05); color: #ddd; }
.scifi-table .warn-text { color: #ffcc00; }
.scifi-table .safe-text { color: #00ff88; }
</style>
