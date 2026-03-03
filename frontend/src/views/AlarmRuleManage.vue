<template>
  <div class="page-wrap">
    <div class="page-header">
      <span class="page-title-text">告警规则管理</span>
      <el-button type="primary" @click="openAdd">
        <el-icon><Plus /></el-icon> 新增规则
      </el-button>
    </div>

    <div class="pm-card">
      <el-table :data="rules" size="small" row-class-name="dark-row">
        <el-table-column prop="id"         label="ID"     width="60" />
        <el-table-column prop="ruleName"   label="规则名称" min-width="140" />
        <el-table-column prop="paramName"  label="监测参数" width="110" />
        <el-table-column prop="paramCode"  label="参数代码" width="130" />
        <el-table-column label="级别" width="80">
          <template #default="{ row }">
            <el-tag :type="levelTag(row.alarmLevel)" size="small">{{ levelLabel(row.alarmLevel) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="条件" width="90">
          <template #default="{ row }">{{ condLabel(row.conditionType) }}</template>
        </el-table-column>
        <el-table-column prop="upperLimit" label="上限"   width="80" />
        <el-table-column prop="lowerLimit" label="下限"   width="80" />
        <el-table-column label="状态" width="80">
          <template #default="{ row }">
            <el-switch
              v-model="row.enabled"
              :active-value="1" :inactive-value="0"
              @change="(v) => toggle(row.id, v)"
            />
          </template>
        </el-table-column>
        <el-table-column label="操作" width="130" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="openEdit(row)">编辑</el-button>
            <el-button link type="danger"  size="small" @click="del(row.id)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <!-- 新增/编辑对话框 -->
    <el-dialog v-model="dialogVis" :title="form.id ? '编辑告警规则' : '新增告警规则'" width="540px" draggable>
      <el-form :model="form" :rules="formRules" ref="formRef" label-width="90px" size="small">
        <el-row :gutter="12">
          <el-col :span="24">
            <el-form-item label="规则名称" prop="ruleName">
              <el-input v-model="form.ruleName" placeholder="请输入规则名称" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="参数代码" prop="paramCode">
              <el-select v-model="form.paramCode" placeholder="选择参数" @change="syncParamName">
                <el-option v-for="p in paramOptions" :key="p.code" :label="p.label" :value="p.code" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="告警级别" prop="alarmLevel">
              <el-select v-model="form.alarmLevel" placeholder="选择级别">
                <el-option label="提示"  :value="1" />
                <el-option label="一般"  :value="2" />
                <el-option label="严重"  :value="3" />
                <el-option label="紧急"  :value="4" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="条件类型" prop="conditionType">
              <el-select v-model="form.conditionType" placeholder="选择条件">
                <el-option label="> 上限" :value="1" />
                <el-option label="< 下限" :value="2" />
                <el-option label="范围外"  :value="3" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="持续秒数">
              <el-input-number v-model="form.durationSec" :min="0" :step="10" style="width:100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12" v-if="form.conditionType !== 2">
            <el-form-item label="上限值">
              <el-input-number v-model="form.upperLimit" :precision="4" style="width:100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12" v-if="form.conditionType !== 1">
            <el-form-item label="下限值">
              <el-input-number v-model="form.lowerLimit" :precision="4" style="width:100%" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="描述">
              <el-input v-model="form.description" type="textarea" :rows="2" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="启用状态">
              <el-switch v-model="form.enabled" :active-value="1" :inactive-value="0" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="dialogVis = false">取消</el-button>
        <el-button type="primary" @click="submit">确认保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
// 告警规则管理页  v1.0
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getAlarmRules, addAlarmRule, updateAlarmRule, deleteAlarmRule, toggleAlarmRule } from '@/api/alarmRule'

const rules    = ref([])
const dialogVis = ref(false)
const formRef   = ref()

const paramOptions = [
  { code: 'voltage_a',        label: 'A相电压 (V)' },
  { code: 'current_a',        label: 'A相电流 (A)' },
  { code: 'active_power',     label: '有功功率 (kW)' },
  { code: 'power_factor',     label: '功率因数' },
  { code: 'frequency',        label: '频率 (Hz)' },
  { code: 'voltage_thd_a',    label: '电压THD (%)' },
  { code: 'current_thd_a',    label: '电流THD (%)' },
  { code: 'temperature',      label: '设备温度 (°C)' },
  { code: 'current_unbalance',label: '电流不平衡度 (%)' },
]

const emptyForm = () => ({
  id: null, ruleName: '', paramCode: '', paramName: '',
  alarmLevel: 2, conditionType: 1, upperLimit: null, lowerLimit: null,
  durationSec: 0, description: '', enabled: 1
})
const form = reactive(emptyForm())

const formRules = {
  ruleName:      [{ required: true, message: '请输入规则名称', trigger: 'blur' }],
  paramCode:     [{ required: true, message: '请选择参数',     trigger: 'change' }],
  alarmLevel:    [{ required: true, message: '请选择级别',     trigger: 'change' }],
  conditionType: [{ required: true, message: '请选择条件',     trigger: 'change' }],
}

const levelTag   = (l) => ['', 'info', '', 'warning', 'danger'][l] || ''
const levelLabel = (l) => ['', '提示', '一般', '严重', '紧急'][l] || '--'
const condLabel  = (c) => ({ 1: '>上限', 2: '<下限', 3: '范围外' })[c] || '--'

function syncParamName(code) {
  const p = paramOptions.find(x => x.code === code)
  form.paramName = p ? p.label.split(' ')[0] : code
}

async function load() {
  const res = await getAlarmRules()
  rules.value = res.data || []
}

function openAdd() {
  Object.assign(form, emptyForm())
  dialogVis.value = true
}

function openEdit(row) {
  Object.assign(form, { ...row })
  dialogVis.value = true
}

async function submit() {
  await formRef.value.validate()
  if (form.id) {
    await updateAlarmRule(form.id, form)
    ElMessage.success('更新成功')
  } else {
    await addAlarmRule(form)
    ElMessage.success('新增成功')
  }
  dialogVis.value = false
  load()
}

async function del(id) {
  await ElMessageBox.confirm('确认删除该告警规则？', '提示', { type: 'warning' })
  await deleteAlarmRule(id)
  ElMessage.success('已删除')
  load()
}

async function toggle(id, enabled) {
  await toggleAlarmRule(id, enabled)
}

onMounted(load)
</script>

<style scoped>
.page-header { display:flex; justify-content:space-between; align-items:center; margin-bottom:20px; }
.page-title-text { font-size:18px; font-weight:600; color:#e8f0fe; }
</style>
