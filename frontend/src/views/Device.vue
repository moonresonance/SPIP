<template>
  <div class="page-wrap">
    <div class="page-header">
      <span class="page-title-text">设备档案管理</span>
      <el-button type="primary" @click="openDialog()">
        <el-icon><Plus /></el-icon> 新增设备
      </el-button>
    </div>
    <!-- 搜索栏 -->
    <div class="pm-card" style="margin-bottom:16px">
      <el-row :gutter="12">
        <el-col :span="6"><el-input v-model="query.keyword" placeholder="设备名称/编号" clearable @keyup.enter="loadData" /></el-col>
        <el-col :span="5">
          <el-select v-model="query.deviceTypeId" placeholder="设备类型" clearable>
            <el-option v-for="t in deviceTypes" :key="t.id" :label="t.typeName" :value="t.id" />
          </el-select>
        </el-col>
        <el-col :span="5">
          <el-select v-model="query.status" placeholder="运行状态" clearable>
            <el-option label="运行" :value="1" /><el-option label="停运" :value="0" />
            <el-option label="检修" :value="2" /><el-option label="故障" :value="3" />
          </el-select>
        </el-col>
        <el-col :span="4">
          <el-button type="primary" @click="loadData">搜索</el-button>
          <el-button @click="resetQuery">重置</el-button>
        </el-col>
      </el-row>
    </div>
    <!-- 统计 -->
    <el-row :gutter="12" style="margin-bottom:16px">
      <el-col :span="4" v-for="s in stats" :key="s.label">
        <div class="pm-card stat-card" :style="{ borderColor: s.color }">
          <div class="stat-val" :style="{ color: s.color }">{{ s.value }}</div>
          <div class="stat-lbl">{{ s.label }}</div>
        </div>
      </el-col>
    </el-row>
    <!-- 表格 -->
    <div class="pm-card">
      <el-table :data="tableData" stripe size="small">
        <el-table-column prop="deviceCode"     label="编号"     width="100" />
        <el-table-column prop="deviceName"     label="设备名称" width="140" />
        <el-table-column prop="deviceTypeName" label="类型"     width="90" />
        <el-table-column prop="location"       label="安装位置" />
        <el-table-column prop="ratedVoltage"   label="额定电压(kV)" width="110" />
        <el-table-column prop="ratedPower"     label="额定功率(kW)" width="110" />
        <el-table-column label="运行状态" width="90">
          <template #default="{ row }">
            <el-tag :type="statusType(row.status)" size="small">{{ statusText(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="下次检修日期" width="120">
          <template #default="{ row }">{{ row.nextMaintDate }}</template>
        </el-table-column>
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="openDialog(row)">编辑</el-button>
            <el-button link type="warning" size="small" @click="changeStatus(row)">状态</el-button>
            <el-button link type="danger"  size="small" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination
        v-model:current-page="query.current" v-model:page-size="query.size"
        :total="total" :page-sizes="[10,20,50]"
        layout="total,sizes,prev,pager,next"
        @change="loadData" style="margin-top:12px; justify-content:flex-end; display:flex"
      />
    </div>

    <!-- 新增/编辑弹框 -->
    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑设备' : '新增设备'" width="680px">
      <el-form :model="form" ref="formRef" label-width="110px" :rules="rules">
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="设备编号" prop="deviceCode"><el-input v-model="form.deviceCode" /></el-form-item>
            <el-form-item label="设备名称" prop="deviceName"><el-input v-model="form.deviceName" /></el-form-item>
            <el-form-item label="设备类型" prop="deviceTypeId">
              <el-select v-model="form.deviceTypeId">
                <el-option v-for="t in deviceTypes" :key="t.id" :label="t.typeName" :value="t.id" />
              </el-select>
            </el-form-item>
            <el-form-item label="安装位置"><el-input v-model="form.location" /></el-form-item>
            <el-form-item label="制造厂商"><el-input v-model="form.manufacturer" /></el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="型号规格"><el-input v-model="form.model" /></el-form-item>
            <el-form-item label="额定电压(kV)"><el-input-number v-model="form.ratedVoltage" :precision="2" :min="0" style="width:100%" /></el-form-item>
            <el-form-item label="额定电流(A)"><el-input-number v-model="form.ratedCurrent"  :precision="2" :min="0" style="width:100%" /></el-form-item>
            <el-form-item label="额定功率(kW)"><el-input-number v-model="form.ratedPower"    :precision="2" :min="0" style="width:100%" /></el-form-item>
            <el-form-item label="安装日期"><el-date-picker v-model="form.installDate" type="date" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="备注"><el-input v-model="form.remark" type="textarea" :rows="2" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitForm">确 定</el-button>
      </template>
    </el-dialog>
    <!-- 修改状态弹框 -->
    <el-dialog v-model="statusDialogVisible" title="修改设备状态" width="360px">
      <div style="margin-bottom:12px; color:rgba(232,240,254,0.6); font-size:13px">
        设备：<span style="color:#00d4ff; font-weight:600">{{ statusForm.deviceName }}</span>
      </div>
      <el-form label-width="80px">
        <el-form-item label="当前状态">
          <el-tag :type="statusType(statusForm.currentStatus)" size="default">
            {{ statusText(statusForm.currentStatus) }}
          </el-tag>
        </el-form-item>
        <el-form-item label="新状态">
          <el-select v-model="statusForm.newStatus" placeholder="请选择新状态" style="width:100%">
            <el-option label="🟢 运行" :value="1" />
            <el-option label="⚫ 停运" :value="0" />
            <el-option label="🟡 检修" :value="2" />
            <el-option label="🔴 故障" :value="3" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="statusDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitStatus">确 定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted, reactive } from 'vue'
import { getDevicePage, getDeviceStats, getDeviceTypes, addDevice, updateDevice, deleteDevice, updateStatus } from '@/api/device'
import { ElMessage, ElMessageBox } from 'element-plus'

const tableData   = ref([])
const total       = ref(0)
const deviceTypes = ref([])
const dialogVisible = ref(false)
const statusDialogVisible = ref(false)
const formRef     = ref()
const stats       = ref([])
const query = reactive({ current:1, size:10, keyword:'', status:null, deviceTypeId:null })
const form  = ref({})
const statusForm = ref({ deviceName: '', currentStatus: 0, newStatus: null, deviceId: null })
const rules = {
  deviceCode: [{ required:true, message:'请输入设备编号' }],
  deviceName: [{ required:true, message:'请输入设备名称' }],
  deviceTypeId: [{ required:true, message:'请选择设备类型' }]
}

const statusText = (s) => ['停运','运行','检修','故障'][s] || '未知'
const statusType = (s) => [''    ,'success','warning','danger'][s] || ''

async function loadData() {
  const res = await getDevicePage(query)
  tableData.value = res.data.records || []
  total.value     = res.data.total   || 0
}
async function loadStats() {
  const res = await getDeviceStats()
  const d = res.data
  stats.value = [
    { label:'总设备',value: d.total,       color:'#00d4ff' },
    { label:'运行中',value: d.running,     color:'#52c41a' },
    { label:'检修中',value: d.maintenance, color:'#faad14' },
    { label:'故障',  value: d.fault,       color:'#ff4d4f' },
    { label:'停运',  value: d.stopped,     color:'#888' },
  ]
}
function openDialog(row) {
  form.value = row ? { ...row } : {}
  dialogVisible.value = true
}
async function submitForm() {
  await formRef.value?.validate()
  if (form.value.id) await updateDevice(form.value.id, form.value)
  else await addDevice(form.value)
  ElMessage.success('保存成功')
  dialogVisible.value = false
  loadData(); loadStats()
}
async function remove(row) {
  await ElMessageBox.confirm(`确定删除设备「${row.deviceName}」？`, '警告', { type:'warning' })
  await deleteDevice(row.id)
  ElMessage.success('删除成功')
  loadData(); loadStats()
}
function changeStatus(row) {
  statusForm.value = {
    deviceId: row.id,
    deviceName: row.deviceName,
    currentStatus: row.status,
    newStatus: row.status
  }
  statusDialogVisible.value = true
}
async function submitStatus() {
  if (statusForm.value.newStatus === null) { ElMessage.warning('请选择状态'); return }
  await updateStatus(statusForm.value.deviceId, statusForm.value.newStatus)
  ElMessage.success('状态更新成功')
  statusDialogVisible.value = false
  loadData(); loadStats()
}
function resetQuery() { Object.assign(query, { keyword:'', status:null, deviceTypeId:null }); loadData() }
onMounted(async () => {
  const res = await getDeviceTypes()
  deviceTypes.value = res.data || []
  loadData(); loadStats()
})
</script>

<style scoped>
.page-header { display:flex; justify-content:space-between; align-items:center; margin-bottom:16px; }
.page-title-text { font-size:18px; font-weight:600; color:#e8f0fe; }
.stat-card { text-align:center; padding:12px; border-width:2px; }
.stat-val  { font-size:26px; font-weight:700; }
.stat-lbl  { font-size:12px; color:rgba(232,240,254,0.5); margin-top:4px; }
</style>
