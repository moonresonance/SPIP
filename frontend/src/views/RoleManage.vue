<template>
  <div class="page-wrap">
    <div class="page-header">
      <span class="page-title-text">角色管理</span>
      <el-button type="primary" @click="openDialog()"><el-icon><Plus /></el-icon> 新增角色</el-button>
    </div>

    <!-- 角色列表 -->
    <div class="pm-card" style="margin-bottom:16px">
      <el-table :data="roles" size="small">
        <el-table-column prop="id"          label="ID"      width="60" />
        <el-table-column prop="role_code"   label="角色代码" width="140" />
        <el-table-column prop="role_name"   label="角色名称" width="140" />
        <el-table-column prop="description" label="描述"   />
        <el-table-column prop="userCount"   label="关联用户数" width="100" align="center" />
        <el-table-column label="操作" width="120">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="openDialog(row)">编辑</el-button>
            <el-button link type="danger"  size="small" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <!-- 新增/编辑角色 Dialog -->
    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑角色' : '新增角色'" width="440px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="角色代码">
          <el-input v-model="form.roleCode" placeholder="如 ADMIN / OPERATOR / READONLY" :disabled="!!form.id" />
        </el-form-item>
        <el-form-item label="角色名称">
          <el-input v-model="form.roleName" placeholder="如 管理员" />
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="form.description" type="textarea" :rows="2" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible=false">取消</el-button>
        <el-button type="primary" @click="submitForm">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import request from '@/utils/request'
import { ElMessage, ElMessageBox } from 'element-plus'

const roles = ref([])
const dialogVisible = ref(false)
const form = ref({})

async function loadRoles() {
  try { const res = await request.get('/system/roles'); roles.value = res.data || [] } catch {}
}

function openDialog(row) {
  form.value = row
    ? { id: row.id, roleCode: row.role_code || row.roleCode, roleName: row.role_name || row.roleName, description: row.description }
    : {}
  dialogVisible.value = true
}

async function submitForm() {
  try {
    if (form.value.id) await request.put(`/system/roles/${form.value.id}`, form.value)
    else await request.post('/system/roles', form.value)
    ElMessage.success('保存成功')
    dialogVisible.value = false
    loadRoles()
  } catch {}
}

async function handleDelete(row) {
  await ElMessageBox.confirm(`确定删除角色「${row.role_name || row.roleName}」吗？`, '确认', { type: 'warning' })
  await request.delete(`/system/roles/${row.id}`)
  ElMessage.success('删除成功')
  loadRoles()
}

onMounted(() => { loadRoles() })
</script>

<style scoped>
.page-header { display:flex; justify-content:space-between; align-items:center; margin-bottom:16px; }
.page-title-text { font-size:18px; font-weight:600; color:#e8f0fe; }
</style>
