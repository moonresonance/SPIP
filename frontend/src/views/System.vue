<template>
  <div class="page-wrap">
    <div class="page-header">
      <span class="page-title-text">系统管理</span>
      <el-button type="primary" @click="openDialog()"><el-icon><Plus /></el-icon> 新增用户</el-button>
    </div>
    <div class="pm-card">
      <el-table :data="users" size="small">
        <el-table-column prop="id"       label="ID"     width="60" />
        <el-table-column prop="username" label="用户名" width="120" />
        <el-table-column prop="realName" label="真实姓名" width="120" />
        <el-table-column prop="email"    label="邮箱"   />
        <el-table-column prop="phone"    label="手机号" width="130" />
        <el-table-column label="状态" width="80">
          <template #default="{ row }">
            <el-tag :type="row.status===1 ? 'success' : 'danger'" size="small">{{ row.status===1 ? '启用' : '禁用' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="最后登录" width="160">
          <template #default="{ row }">{{ row.lastLogin?.substring(0,19) ?? '--' }}</template>
        </el-table-column>
        <el-table-column label="操作" width="120">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="openDialog(row)">编辑</el-button>
            <el-button link type="danger"  size="small" @click="toggleStatus(row)">{{ row.status===1 ? '禁用' : '启用' }}</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑用户' : '新增用户'" width="440px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="用户名"><el-input v-model="form.username" :disabled="!!form.id" /></el-form-item>
        <el-form-item label="真实姓名"><el-input v-model="form.realName" /></el-form-item>
        <el-form-item label="邮箱"><el-input v-model="form.email" /></el-form-item>
        <el-form-item label="手机号"><el-input v-model="form.phone" /></el-form-item>
        <el-form-item v-if="!form.id" label="初始密码"><el-input v-model="form.password" type="password" show-password /></el-form-item>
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
import { ElMessage } from 'element-plus'

const users = ref([])
const dialogVisible = ref(false)
const form  = ref({})

async function loadUsers() {
  try { const res = await request.get('/system/users'); users.value = res.data || [] } catch {}
}
function openDialog(row) { form.value = row ? { ...row, password: '' } : { status: 1 }; dialogVisible.value = true }
async function submitForm() {
  try {
    if (form.value.id) await request.put(`/system/users/${form.value.id}`, form.value)
    else await request.post('/system/users', form.value)
    ElMessage.success('保存成功'); dialogVisible.value = false; loadUsers()
  } catch {}
}
async function toggleStatus(row) {
  await request.put(`/system/users/${row.id}`, { ...row, status: row.status === 1 ? 0 : 1 })
  ElMessage.success('状态更新成功'); loadUsers()
}
onMounted(loadUsers)
</script>

<style scoped>
.page-header{ display:flex;justify-content:space-between;align-items:center;margin-bottom:16px; }
.page-title-text{ font-size:18px;font-weight:600;color:#e8f0fe; }
</style>
