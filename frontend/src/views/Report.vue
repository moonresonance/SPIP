<template>
  <div class="page-wrap">
    <div class="page-header">
      <span class="page-title-text">报表中心</span>
    </div>

    <el-row :gutter="16">
      <!-- ===== 左侧：生成表单 ===== -->
      <el-col :span="11">
        <div class="pm-card form-card">
          <h3 class="card-title">生成报表</h3>
          <el-form :model="form" label-width="96px">
            <el-form-item label="报表名称">
              <el-input v-model="form.taskName" placeholder="如：3月用电日报" />
            </el-form-item>
            <el-form-item label="统计粒度">
              <el-radio-group v-model="form.statType" style="width:100%">
                <el-radio-button :value="1">小时</el-radio-button>
                <el-radio-button :value="2">天</el-radio-button>
                <el-radio-button :value="3">月</el-radio-button>
              </el-radio-group>
            </el-form-item>
            <el-form-item label="选择设备">
              <el-select class="dark-select" v-model="form.deviceIds" multiple placeholder="全部设备" style="width:100%" clearable>
                <el-option v-for="d in deviceList" :key="d.id" :label="d.deviceName" :value="d.id" />
              </el-select>
            </el-form-item>
            <el-form-item label="时间范围">
              <el-date-picker
                v-model="form.timeRange" type="datetimerange"
                start-placeholder="开始时间" end-placeholder="结束时间"
                format="YYYY-MM-DD HH:mm" value-format="YYYY-MM-DD HH:mm:ss"
                style="width:100%" clearable
              />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="loading" @click="preview" style="width:100%">
                <el-icon><DataAnalysis /></el-icon>&nbsp;预览报表
              </el-button>
            </el-form-item>
            <el-form-item v-if="reportData">
              <el-button @click="exportCsv" style="width:100%">
                <el-icon><Download /></el-icon>&nbsp;导出 CSV
              </el-button>
            </el-form-item>
          </el-form>

          <!-- 报表说明 -->
          <el-divider />
          <div class="tip-list">
            <div class="tip-item" v-for="tip in tips" :key="tip.t">
              <el-icon :size="20" :style="{ color: tip.color }"><component :is="tip.icon" /></el-icon>
              <div>
                <p class="tip-title">{{ tip.t }}</p>
                <p class="tip-desc">{{ tip.d }}</p>
              </div>
            </div>
          </div>
        </div>
      </el-col>

      <!-- ===== 右侧：在线预览面板 ===== -->
      <el-col :span="13">
        <div class="pm-card preview-card">
          <!-- 未生成时的引导 -->
          <div v-if="!reportData" class="empty-guide">
            <el-icon :size="64" color="rgba(0,212,255,0.3)"><Document /></el-icon>
            <p>填写左侧参数后点击"预览报表"查看在线数据</p>
          </div>

          <!-- ===== 预览内容 ===== -->
          <template v-else>
            <!-- 报表标题 -->
            <div class="preview-header">
              <span class="preview-title">{{ reportData.reportName }}</span>
              <span class="preview-meta">
                {{ reportData.startTime ? reportData.startTime.substring(0,10) : '全部' }}
                {{ reportData.endTime ? ' ~ ' + reportData.endTime.substring(0,10) : '' }}
                &nbsp;·&nbsp;共 {{ reportData.rowCount }} 条记录
              </span>
            </div>

            <!-- KPI 卡片 -->
            <el-row :gutter="12" class="kpi-row">
              <el-col :span="6" v-for="k in kpiCards" :key="k.label">
                <div class="kpi-card">
                  <p class="kpi-val">{{ k.val }}</p>
                  <p class="kpi-label">{{ k.label }}</p>
                </div>
              </el-col>
            </el-row>

            <!-- 趋势图 -->
            <div ref="chartEl" class="trend-chart"></div>

            <!-- 数据表格 -->
            <div class="table-wrap">
              <el-table
                :data="reportData.rows"
                size="small"
                max-height="320"
                stripe
                style="width:100%"
              >
                <el-table-column
                  v-for="col in reportData.columns"
                  :key="col"
                  :prop="col"
                  :label="col"
                  :min-width="col === '时间' || col === '设备' ? 110 : 100"
                />
              </el-table>
            </div>
          </template>
        </div>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, reactive, computed, watch, onMounted, nextTick } from 'vue'
import * as echarts from 'echarts'
import { getDeviceList } from '@/api/device'
import request from '@/utils/request'
import { ElMessage } from 'element-plus'

const deviceList = ref([])
const loading    = ref(false)
const reportData = ref(null)
const chartEl    = ref()
let chart

const form = reactive({
  taskName: '', statType: 2, deviceIds: [], timeRange: []
})

const tips = [
  { t: '负荷分析', d: '有功功率趋势、峰谷时段',   icon: 'TrendCharts', color: '#00d4ff' },
  { t: '用电统计', d: '区间总用电量、日均电量',     icon: 'Coin',        color: '#52c41a' },
  { t: '电能质量', d: '谐波失真、不平衡度统计',     icon: 'Warning',     color: '#faad14' },
  { t: '告警汇总', d: '区间告警次数、处理情况',     icon: 'Bell',        color: '#ff4d4f' },
]

const kpiCards = computed(() => {
  if (!reportData.value) return []
  const d = reportData.value
  return [
    { label: '总用电量 (kWh)', val: d.totalEnergy.toFixed(2) },
    { label: '最大功率 (kW)',  val: d.maxPower.toFixed(1) },
    { label: '平均功率因数',   val: d.avgPowerFactor.toFixed(4) },
    { label: '区间告警数',     val: d.alarmCount },
  ]
})

async function preview() {
  if (!form.taskName) { ElMessage.warning('请输入报表名称'); return }
  loading.value = true
  try {
    const [start, end] = form.timeRange?.length ? form.timeRange : [null, null]
    const params = {
      statType: form.statType,
      reportName: form.taskName,
      ...(form.deviceIds?.length && { deviceIds: form.deviceIds.join(',') }),
      ...(start && { startTime: start }),
      ...(end   && { endTime:   end }),
    }
    const res = await request.get('/report/preview', { params })
    reportData.value = res.data
    ElMessage.success(`预览完成，共 ${res.data.rowCount} 条`)
    await nextTick()
    drawChart()
  } catch (e) {
    ElMessage.error('报表生成失败')
  } finally {
    loading.value = false
  }
}

function drawChart() {
  if (!chartEl.value || !reportData.value?.rows?.length) return
  if (!chart) chart = echarts.init(chartEl.value)
  const rows  = reportData.value.rows
  const xData = rows.map(r => r['时间'] || '')
  const yData = rows.map(r => Number(r['平均功率(kW)']) || 0)
  chart.setOption({
    backgroundColor: 'transparent',
    tooltip: { trigger: 'axis' },
    grid: { left: 50, right: 20, top: 20, bottom: 30 },
    xAxis: { type: 'category', data: xData, axisLabel: { color: 'rgba(232,240,254,0.5)', fontSize: 10 }, axisLine: { lineStyle: { color: 'rgba(232,240,254,0.2)' } } },
    yAxis: { type: 'value', name: 'kW', nameTextStyle: { color: 'rgba(232,240,254,0.4)' }, axisLabel: { color: 'rgba(232,240,254,0.5)' }, splitLine: { lineStyle: { color: 'rgba(255,255,255,0.05)' } } },
    series: [{ name: '平均功率', type: 'bar', data: yData, itemStyle: { color: { type: 'linear', x:0, y:0, x2:0, y2:1, colorStops: [{ offset:0, color:'#00d4ff' }, { offset:1, color:'#0050b3' }] } }, barMaxWidth: 30 }]
  })
}

function exportCsv() {
  if (!reportData.value) return
  const cols = reportData.value.columns
  const rows = reportData.value.rows
  const lines = [cols.join(','), ...rows.map(r => cols.map(c => r[c] ?? '').join(','))]
  const blob = new Blob(['\uFEFF' + lines.join('\n')], { type: 'text/csv;charset=utf-8' })
  const url  = URL.createObjectURL(blob)
  const a    = document.createElement('a')
  a.href = url; a.download = `${reportData.value.reportName}.csv`; a.click()
  URL.revokeObjectURL(url)
  ElMessage.success('CSV 已导出')
}

onMounted(async () => {
  const r = await getDeviceList()
  deviceList.value = r.data || []
})
</script>

<style scoped>
.page-header { display:flex; align-items:center; margin-bottom:16px; }
.page-title-text { font-size:18px; font-weight:600; color:#e8f0fe; }

.form-card  { padding:20px; }
.card-title { color:#00d4ff; margin:0 0 20px; font-size:17px; font-weight:600; }

.tip-list  { display:flex; flex-direction:column; gap:8px; }
.tip-item  { display:flex; align-items:flex-start; gap:10px; padding:10px; background:rgba(255,255,255,0.03); border-radius:8px; }
.tip-title { font-size:12px; font-weight:600; color:#e8f0fe; margin:0 0 2px; }
.tip-desc  { font-size:11px; color:rgba(232,240,254,0.4); margin:0; }

.preview-card { padding:20px; min-height:500px; }
.empty-guide  { display:flex; flex-direction:column; align-items:center; justify-content:center; gap:16px; height:400px; color:rgba(232,240,254,0.3); font-size:14px; }

.preview-header { display:flex; align-items:baseline; gap:12px; margin-bottom:16px; }
.preview-title  { font-size:16px; font-weight:700; color:#e8f0fe; }
.preview-meta   { font-size:12px; color:rgba(232,240,254,0.45); }

.kpi-row { margin-bottom:16px; }
.kpi-card { background:rgba(0,212,255,0.08); border:1px solid rgba(0,212,255,0.2); border-radius:8px; padding:12px; text-align:center; }
.kpi-val  { font-size:22px; font-weight:700; color:#00d4ff; margin:0 0 4px; }
.kpi-label{ font-size:11px; color:rgba(232,240,254,0.5); margin:0; }

.trend-chart { height:160px; margin-bottom:16px; }

.table-wrap :deep(.el-table) { background:transparent !important; }
.table-wrap :deep(.el-table tr)         { background:transparent !important; }
.table-wrap :deep(.el-table th)         { background:rgba(0,212,255,0.06) !important; color:rgba(232,240,254,0.6); font-size:11px; }
.table-wrap :deep(.el-table td)         { color:rgba(232,240,254,0.8); border-color:rgba(255,255,255,0.05); font-size:11px; }
.table-wrap :deep(.el-table--striped .el-table__body tr.el-table__row--striped td) { background:rgba(255,255,255,0.02) !important; }


</style>

<!-- 非 scoped：穿透 Element Plus 多选标签白底 -->
<style>
/* 覆盖 el-select（.dark-select）多选模式下选中标签的白色背景 */
.dark-select .el-tag.el-tag--info {
  background-color: rgba(0, 212, 255, 0.12) !important;
  border-color: rgba(0, 212, 255, 0.3) !important;
  color: #00d4ff !important;
}
.dark-select .el-tag.el-tag--info .el-tag__close {
  color: rgba(0, 212, 255, 0.7) !important;
}
.dark-select .el-tag.el-tag--info .el-tag__close:hover {
  background-color: rgba(0, 212, 255, 0.25) !important;
  color: #fff !important;
}
/* 输入框深色适配 */
.dark-select .el-input__wrapper {
  background-color: rgba(255, 255, 255, 0.06) !important;
  box-shadow: 0 0 0 1px rgba(255,255,255,0.15) inset !important;
}
.dark-select .el-input__placeholder,
.dark-select input::placeholder {
  color: rgba(232,240,254,0.3) !important;
}
</style>
