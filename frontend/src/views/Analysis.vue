<template>
  <div class="page-wrap">
    <div class="page-header">
      <span class="page-title-text">数据分析与电能质量</span>
    </div>
    <!-- 查询表单 -->
    <div class="pm-card" style="margin-bottom:16px">
      <el-row :gutter="12">
        <el-col :span="6">
          <el-select v-model="form.deviceId" placeholder="选择设备" clearable>
            <el-option v-for="d in deviceList" :key="d.id" :label="d.deviceName" :value="d.id" />
          </el-select>
        </el-col>
        <el-col :span="4">
          <el-select v-model="form.statType" placeholder="统计粒度">
            <el-option label="小时" :value="1" /><el-option label="天" :value="2" /><el-option label="月" :value="3" />
          </el-select>
        </el-col>
        <el-col :span="10">
          <el-date-picker
            v-model="form.timeRange"
            type="daterange"
            start-placeholder="开始日期（可不选）"
            end-placeholder="结束日期（可不选）"
            format="YYYY-MM-DD"
            value-format="YYYY-MM-DD HH:mm:ss"
            style="width:100%"
            clearable
          />
        </el-col>
        <el-col :span="4">
          <el-button type="primary" @click="query">查询</el-button>
        </el-col>
      </el-row>
    </div>
    <!-- KPI -->
    <el-row :gutter="12" style="margin-bottom:16px">
      <el-col :span="6"><div class="pm-card kpi-mini"><p class="kpi-mini-v" style="color:#00d4ff">{{ summary.totalEnergy.toFixed(1) }} kWh</p><p class="kpi-mini-l">区间总用电量</p></div></el-col>
      <el-col :span="6"><div class="pm-card kpi-mini"><p class="kpi-mini-v" style="color:#52c41a">{{ summary.maxPower }} kW</p><p class="kpi-mini-l">最大有功功率</p></div></el-col>
      <el-col :span="6"><div class="pm-card kpi-mini"><p class="kpi-mini-v" style="color:#faad14">{{ summary.avgPF }}</p><p class="kpi-mini-l">平均功率因数</p></div></el-col>
      <el-col :span="6"><div class="pm-card kpi-mini"><p class="kpi-mini-v" style="color:#ff7a45">{{ summary.avgThd }} %</p><p class="kpi-mini-l">平均电压THD</p></div></el-col>
    </el-row>
    <!-- 图表 -->
    <el-row :gutter="16">
      <el-col :span="12">
        <div class="pm-card chart-card">
          <div class="card-title">负荷趋势（有功功率 kW）</div>
          <div ref="loadEl" style="height:280px"></div>
        </div>
      </el-col>
      <el-col :span="12">
        <div class="pm-card chart-card">
          <div class="card-title">电能质量趋势（电压THD %）</div>
          <div ref="thdEl" style="height:280px"></div>
        </div>
      </el-col>
    </el-row>
    <!-- 数据表格 -->
    <div class="pm-card" style="margin-top:16px">
      <div class="card-title">统计详情</div>
      <el-table :data="tableData" size="small" max-height="260">
        <el-table-column label="统计时间"    width="150"><template #default="{row}">{{ row.statTime?.substring(0,16) }}</template></el-table-column>
        <el-table-column prop="avgActivePower" label="平均有功功率(kW)"  />
        <el-table-column prop="maxActivePower" label="最大有功功率(kW)"  />
        <el-table-column prop="totalEnergy"    label="用电量(kWh)"       />
        <el-table-column prop="avgPowerFactor" label="平均功率因数"      />
        <el-table-column prop="avgThdVoltage"  label="平均电压THD(%)"    />
        <el-table-column prop="maxDemand"      label="最大需量(kW)"      />
      </el-table>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import * as echarts from 'echarts'
import { getLoadTrend, getTotalEnergy } from '@/api/analysis'
import { getDeviceList } from '@/api/device'

const deviceList = ref([])
const tableData  = ref([])
const loadEl     = ref()
const thdEl      = ref()
let loadChart, thdChart
const form = reactive({ deviceId: null, statType: 2, timeRange: [] })
const summary = reactive({ totalEnergy:0, maxPower:'--', avgPF:'--', avgThd:'--' })

async function query() {
  const [start, end] = Array.isArray(form.timeRange) ? form.timeRange : [null, null]
  const params = {
    statType: form.statType,
    ...(form.deviceId  && { deviceId:  form.deviceId }),
    ...(start          && { startTime: start }),
    ...(end            && { endTime:   end }),
  }
  const res = await getLoadTrend(params)
  const rows = res.data || []
  tableData.value = rows
  // KPI
  if (rows.length) {
    const totalRes = await getTotalEnergy(params)
    summary.totalEnergy = totalRes.data || 0
    summary.maxPower    = Math.max(...rows.map(r => r.maxActivePower || 0)).toFixed(1)
    summary.avgPF       = (rows.reduce((a,r) => a + (r.avgPowerFactor||0), 0) / rows.length).toFixed(4)
    summary.avgThd      = (rows.reduce((a,r) => a + (r.avgThdVoltage||0), 0) / rows.length).toFixed(2)
  } else {
    summary.totalEnergy = 0; summary.maxPower = '--'; summary.avgPF = '--'; summary.avgThd = '--'
  }
  // X 轴标签按粒度显示不同格式
  const xFmt = (s) => {
    if (!s) return ''
    if (form.statType === 1) return s.substring(5, 16)   // 03-01 14:00
    if (form.statType === 3) return s.substring(0, 7)     // 2026-03
    return s.substring(0, 10)                             // 2026-03-01
  }
  const xData = rows.map(r => xFmt(r.statTime))
  drawChart('load', xData, rows.map(r => r.avgActivePower), '有功功率 kW', '#00d4ff', loadEl)
  drawChart('thd',  xData, rows.map(r => r.avgThdVoltage),  '电压THD %',   '#ff7a45', thdEl)
}

function drawChart(type, xData, yData, name, color, elRef) {
  let chart = echarts.getInstanceByDom(elRef.value) || echarts.init(elRef.value)
  chart.setOption({
    backgroundColor:'transparent',
    tooltip:{ trigger:'axis' },
    grid:{ left:50,right:20,top:30,bottom:30 },
    xAxis:{ type:'category',data:xData,axisLabel:{ color:'rgba(232,240,254,0.5)' },axisLine:{ lineStyle:{ color:'rgba(232,240,254,0.2)' } } },
    yAxis:{ type:'value',axisLabel:{ color:'rgba(232,240,254,0.5)' },splitLine:{ lineStyle:{ color:'rgba(232,240,254,0.05)' } } },
    series:[{ name,type:'bar',data:yData,itemStyle:{ color, borderRadius:[4,4,0,0] } }]
  })
  if (type==='load') loadChart = chart; else thdChart = chart
}

onMounted(async () => { const r = await getDeviceList(); deviceList.value = r.data || [] })
</script>

<style scoped>
.page-header{ display:flex;align-items:center;margin-bottom:16px; }
.page-title-text{ font-size:18px;font-weight:600;color:#e8f0fe; }
.kpi-mini{ text-align:center;padding:16px; }
.kpi-mini-v{ font-size:24px;font-weight:700;margin-bottom:4px; }
.kpi-mini-l{ font-size:12px;color:rgba(232,240,254,0.4); }
.chart-card{ }.card-title{ font-size:15px;font-weight:600;margin-bottom:12px; }
</style>
