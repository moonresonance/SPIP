<template>
  <div class="page-wrap">
    <el-tabs v-model="activeTab" class="pm-tabs">
      <!-- 告警记录 -->
      <el-tab-pane label="告警记录" name="records">
        <div class="pm-card" style="margin-bottom:16px">
          <el-row :gutter="12">
            <el-col :span="4"><el-select v-model="rQuery.status" placeholder="状态" clearable>
              <el-option label="未确认" :value="0" /><el-option label="已确认" :value="1" />
              <el-option label="已处理" :value="2" /><el-option label="已关闭" :value="3" />
            </el-select></el-col>
            <el-col :span="4"><el-select v-model="rQuery.alarmLevel" placeholder="级别" clearable>
              <el-option label="提示" :value="1" /><el-option label="一般" :value="2" />
              <el-option label="严重" :value="3" /><el-option label="紧急" :value="4" />
            </el-select></el-col>
            <el-col :span="10"><el-date-picker v-model="rQuery.timeRange" type="datetimerange" start-placeholder="开始时间" end-placeholder="结束时间" format="YYYY-MM-DD HH:mm" value-format="YYYY-MM-DD HH:mm:ss" style="width:100%" /></el-col>
            <el-col :span="4"><el-button type="primary" @click="loadRecords">搜索</el-button></el-col>
          </el-row>
        </div>
        <div class="pm-card">
          <el-table :data="records" size="small">
            <el-table-column prop="alarmNo"     label="告警编号"  width="140" />
            <el-table-column prop="deviceName"  label="设备名称"  width="130" />
            <el-table-column label="级别" width="70">
              <template #default="{ row }">
                <el-tag :type="levelType(row.alarmLevel)" size="small">{{ levelText(row.alarmLevel) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="alarmTitle"  label="告警标题" />
            <el-table-column prop="actualValue" label="实际值" width="80" />
            <el-table-column label="状态" width="80">
              <template #default="{ row }">
                <el-tag :type="statusType(row.status)" size="small">{{ statusText(row.status) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="告警时间" width="160">
              <template #default="{ row }">{{ row.alarmTime?.substring(0,19) }}</template>
            </el-table-column>
            <el-table-column label="操作" width="180" fixed="right">
              <template #default="{ row }">
                <el-button v-if="row.status===0" link type="warning" size="small" @click="confirmAlarm(row)">确认</el-button>
                <el-button v-if="row.status<=1"  link type="primary" size="small" @click="openHandle(row)">处理</el-button>
                <el-button v-if="row.status<=2"  link type="info"    size="small" @click="closeAlarm(row)">关闭</el-button>
              </template>
            </el-table-column>
          </el-table>
          <el-pagination v-model:current-page="rQuery.current" v-model:page-size="rQuery.size" :total="rTotal" layout="total,prev,pager,next" @change="loadRecords" style="margin-top:12px;justify-content:flex-end;display:flex" />
        </div>
      </el-tab-pane>

      <!-- 告警规则 -->
      <el-tab-pane label="告警规则配置" name="rules">
        <div class="pm-card" style="margin-bottom:12px;text-align:right">
          <el-button type="primary" @click="openRuleDialog()"><el-icon><Plus /></el-icon> 新增规则</el-button>
        </div>
        <div class="pm-card">
          <el-table :data="rules" size="small">
            <el-table-column prop="ruleName"     label="规则名称" />
            <el-table-column prop="paramName"    label="监测参数" width="100" />
            <el-table-column label="级别" width="70"><template #default="{ row }"><el-tag :type="levelType(row.alarmLevel)" size="small">{{ levelText(row.alarmLevel) }}</el-tag></template></el-table-column>
            <el-table-column prop="upperLimit"   label="上限值"  width="80" />
            <el-table-column prop="lowerLimit"   label="下限值"  width="80" />
            <el-table-column prop="durationSec"  label="持续(s)" width="80" />
            <el-table-column label="启用" width="70"><template #default="{ row }"><el-switch :model-value="row.enabled===1" @change="(v) => toggleRule(row, v)" /></template></el-table-column>
            <el-table-column label="操作" width="120"><template #default="{ row }"><el-button link type="primary" size="small" @click="openRuleDialog(row)">编辑</el-button><el-button link type="danger" size="small" @click="removeRule(row)">删除</el-button></template></el-table-column>
          </el-table>
        </div>
      </el-tab-pane>
    </el-tabs>

    <!-- 处理弹框 -->
    <el-dialog v-model="handleVisible" title="处理告警" width="400px">
      <el-form :model="handleForm" label-width="80px">
        <el-form-item label="处理说明">
          <el-input v-model="handleForm.note" type="textarea" :rows="4" placeholder="请输入处理说明" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="handleVisible=false">取消</el-button>
        <el-button type="primary" @click="submitHandle">确定</el-button>
      </template>
    </el-dialog>

    <!-- 规则编辑弹框 -->
    <el-dialog v-model="ruleDialogVisible" :title="ruleForm.id ? '编辑规则' : '新增规则'" width="500px">
      <el-form :model="ruleForm" label-width="100px">
        <el-form-item label="规则名称"><el-input v-model="ruleForm.ruleName" /></el-form-item>
        <el-form-item label="参数编码"><el-input v-model="ruleForm.paramCode" placeholder="如:voltage_a" /></el-form-item>
        <el-form-item label="参数名称"><el-input v-model="ruleForm.paramName" /></el-form-item>
        <el-form-item label="告警级别">
          <el-select v-model="ruleForm.alarmLevel"><el-option label="1-提示" :value="1" /><el-option label="2-一般" :value="2" /><el-option label="3-严重" :value="3" /><el-option label="4-紧急" :value="4" /></el-select>
        </el-form-item>
        <el-form-item label="上限值"><el-input-number v-model="ruleForm.upperLimit" :precision="2" style="width:100%" /></el-form-item>
        <el-form-item label="下限值"><el-input-number v-model="ruleForm.lowerLimit" :precision="2" style="width:100%" /></el-form-item>
        <el-form-item label="持续时间(s)"><el-input-number v-model="ruleForm.durationSec" :min="0" style="width:100%" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="ruleDialogVisible=false">取消</el-button>
        <el-button type="primary" @click="submitRule">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { getAlarmPage, confirmAlarm as apiConfirm, handleAlarm as apiHandle, closeAlarm as apiClose, getRuleList, addRule, updateRule, deleteRule, toggleRule as apiToggle } from '@/api/alarm'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useAuthStore } from '@/store/auth'

const authStore = useAuthStore()
const activeTab = ref('records')
const records   = ref([])
const rTotal    = ref(0)
const rules     = ref([])
const handleVisible = ref(false)
const ruleDialogVisible = ref(false)
const handleForm = ref({ alarmId: null, note: '' })
const ruleForm   = ref({})
const rQuery = reactive({ current:1, size:10, status:null, alarmLevel:null, timeRange:[] })

const levelText = (l) => ['','提示','一般','严重','紧急'][l] || ''
const levelType = (l) => ['','info','warning','','danger'][l] || ''
const statusText = (s) => ['未确认','已确认','已处理','已关闭'][s] || ''
const statusType = (s) => ['danger','warning','success','info'][s] || ''

async function loadRecords() {
  const params = { current: rQuery.current, size: rQuery.size, status: rQuery.status, alarmLevel: rQuery.alarmLevel }
  if (rQuery.timeRange?.length) { params.startTime = rQuery.timeRange[0]; params.endTime = rQuery.timeRange[1] }
  const res = await getAlarmPage(params)
  records.value = res.data.records || []
  rTotal.value  = res.data.total   || 0
}
async function loadRules() { const res = await getRuleList(); rules.value = res.data || [] }
async function confirmAlarm(row) { await apiConfirm(row.id); ElMessage.success('已确认'); loadRecords() }
function openHandle(row) { handleForm.value = { alarmId: row.id, note: '' }; handleVisible.value = true }
async function submitHandle() {
  await apiHandle(handleForm.value.alarmId, { handleNote: handleForm.value.note, handlerId: authStore.userInfo.userId })
  ElMessage.success('处理成功')
  handleVisible.value = false
  loadRecords()
}
async function closeAlarm(row) { await apiClose(row.id); ElMessage.success('已关闭'); loadRecords() }
function openRuleDialog(row) { ruleForm.value = row ? {...row} : { durationSec: 30, alarmLevel: 2 }; ruleDialogVisible.value = true }
async function submitRule() {
  if (ruleForm.value.id) await updateRule(ruleForm.value.id, ruleForm.value)
  else await addRule(ruleForm.value)
  ElMessage.success('保存成功'); ruleDialogVisible.value = false; loadRules()
}
async function removeRule(row) {
  await ElMessageBox.confirm(`确定删除规则「${row.ruleName}」？`, '警告', { type:'warning' })
  await deleteRule(row.id); ElMessage.success('删除成功'); loadRules()
}
async function toggleRule(row, enabled) { await apiToggle(row.id, enabled ? 1 : 0); loadRules() }
onMounted(() => { loadRecords(); loadRules() })
</script>

<style scoped>
.pm-tabs :deep(.el-tabs__nav-wrap::after) { background: rgba(0,212,255,0.1); }
.pm-tabs :deep(.el-tabs__item) { color: rgba(232,240,254,0.5); }
.pm-tabs :deep(.el-tabs__item.is-active) { color: #00d4ff; }
.pm-tabs :deep(.el-tabs__active-bar) { background: #00d4ff; }
</style>
