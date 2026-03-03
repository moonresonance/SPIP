<template>
  <div class="page-wrap">
    <div class="page-header">
      <span class="page-title-text">IoT 网关管理</span>
      <div style="display:flex; gap:8px">
        <el-input v-model="keyword" placeholder="搜索网关名称/编号/IP" style="width:220px" clearable @keyup.enter="load" />
        <el-button @click="load">搜索</el-button>
        <el-button type="primary" @click="openAdd">
          <el-icon><Plus /></el-icon> 新增网关
        </el-button>
      </div>
    </div>

    <div class="pm-card">
      <el-table :data="list" size="small">
        <el-table-column prop="id"              label="ID"     width="60" />
        <el-table-column prop="gatewayCode"     label="网关编号"  width="110" />
        <el-table-column prop="gatewayName"     label="网关名称"  min-width="130" />
        <el-table-column prop="ipAddress"       label="IP 地址"  width="130" />
        <el-table-column prop="port"            label="端口"     width="70" />
        <el-table-column prop="protocol"        label="协议"     width="80" />
        <el-table-column prop="networkType"     label="网络类型"  width="100" />
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'danger'" size="small">
              {{ row.status === 1 ? '在线' : '离线' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="lastHeartbeat" label="最后心跳" width="155">
          <template #default="{ row }">{{ row.lastHeartbeat?.substring(0,19) ?? '--' }}</template>
        </el-table-column>
        <el-table-column prop="location"  label="位置"  min-width="120" />
        <el-table-column prop="firmwareVersion" label="固件版本" width="100" />
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="openEdit(row)">编辑</el-button>
            <el-button link :type="row.status===1?'warning':'success'" size="small"
              @click="toggleStatus(row)">{{ row.status===1?'下线':'上线' }}</el-button>
            <el-button link type="danger" size="small" @click="del(row.id)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <!-- 新增/编辑对话框 -->
    <el-dialog v-model="dialogVis" :title="form.id ? '编辑网关' : '新增网关'" width="540px" draggable>
      <el-form :model="form" ref="formRef" :rules="formRules" label-width="90px" size="small">
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="网关编号" prop="gatewayCode">
              <el-input v-model="form.gatewayCode" placeholder="如 GW001" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="网关名称" prop="gatewayName">
              <el-input v-model="form.gatewayName" placeholder="如 1号变电站网关" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="IP 地址">
              <el-input v-model="form.ipAddress" placeholder="192.168.1.xxx" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="端口">
              <el-input-number v-model="form.port" :min="1" :max="65535" style="width:100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="通信协议">
              <el-select v-model="form.protocol" placeholder="选择协议">
                <el-option v-for="p in ['MQTT','Modbus','IEC104','HTTP','OPC-UA']" :key="p" :label="p" :value="p" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="网络类型">
              <el-select v-model="form.networkType" placeholder="选择网络">
                <el-option v-for="n in ['光纤','工业以太网','4G/5G','WiFi','RS485']" :key="n" :label="n" :value="n" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="固件版本">
              <el-input v-model="form.firmwareVersion" placeholder="如 v2.3.1" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="在线状态">
              <el-select v-model="form.status">
                <el-option label="在线" :value="1" />
                <el-option label="离线" :value="0" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="安装位置">
              <el-input v-model="form.location" placeholder="如 1号变电站一楼配电室" />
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
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getGatewayList, addGateway, updateGateway, deleteGateway, toggleGateway } from '@/api/gateway'

const list     = ref([])
const keyword  = ref('')
const dialogVis = ref(false)
const formRef   = ref()

const emptyForm = () => ({
  id: null, gatewayCode: '', gatewayName: '', ipAddress: '',
  port: 1883, protocol: 'MQTT', networkType: '光纤',
  firmwareVersion: '', location: '', status: 1
})
const form = reactive(emptyForm())

const formRules = {
  gatewayCode: [{ required: true, message: '请填写网关编号', trigger: 'blur' }],
  gatewayName: [{ required: true, message: '请填写网关名称', trigger: 'blur' }],
}

async function load() {
  const res = await getGatewayList({ keyword: keyword.value || undefined })
  list.value = res.data || []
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
    await updateGateway(form.id, form)
    ElMessage.success('更新成功')
  } else {
    await addGateway(form)
    ElMessage.success('新增成功')
  }
  dialogVis.value = false
  load()
}

async function del(id) {
  await ElMessageBox.confirm('确认删除该网关？', '提示', { type: 'warning' })
  await deleteGateway(id)
  ElMessage.success('已删除')
  load()
}

async function toggleStatus(row) {
  const newStatus = row.status === 1 ? 0 : 1
  await toggleGateway(row.id, newStatus)
  row.status = newStatus
  ElMessage.success(newStatus === 1 ? '网关已上线' : '网关已离线')
}

onMounted(load)
</script>

<style scoped>
.page-header { display:flex; justify-content:space-between; align-items:center; margin-bottom:20px; }
.page-title-text { font-size:18px; font-weight:600; color:#e8f0fe; }
</style>
