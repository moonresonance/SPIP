<template>
  <div class="login-page">
    <div class="login-bg">
      <div class="particle" v-for="i in 20" :key="i" :style="particleStyle(i)"></div>
    </div>
    <div class="login-card">
      <div class="login-header">
        <el-icon class="title-icon"><Lightning /></el-icon>
        <h1 class="title">智能配电监控系统</h1>
        <p class="subtitle">Smart Power Distribution Monitoring System</p>
      </div>
      <el-form :model="form" :rules="rules" ref="formRef" class="login-form" size="large">
        <el-form-item prop="username">
          <el-input
            v-model="form.username"
            placeholder="请输入用户名"
            prefix-icon="User"
            clearable
            @keyup.enter="handleLogin"
          />
        </el-form-item>
        <el-form-item prop="password">
          <el-input
            v-model="form.password"
            type="password"
            placeholder="请输入密码"
            prefix-icon="Lock"
            show-password
            clearable
            @keyup.enter="handleLogin"
          />
        </el-form-item>
        <el-form-item>
          <el-button
            type="primary"
            :loading="loading"
            class="login-btn"
            @click="handleLogin"
          >
            {{ loading ? '登录中...' : '立即登录' }}
          </el-button>
        </el-form-item>
      </el-form>
      <div class="login-hint">
        <p>演示账号：admin / admin123</p>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useAuthStore } from '@/store/auth'
import { ElMessage } from 'element-plus'

const router = useRouter()
const route  = useRoute()
const authStore = useAuthStore()
const formRef = ref()
const loading = ref(false)
const form = reactive({ username: 'admin', password: 'admin123' })
const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码',   trigger: 'blur' }]
}

async function handleLogin() {
  await formRef.value?.validate()
  loading.value = true
  try {
    await authStore.login(form.username, form.password)
    ElMessage.success('登录成功')
    router.push(route.query.redirect || '/dashboard')
  } catch (e) {
    // error handled in request interceptor
  } finally {
    loading.value = false
  }
}

function particleStyle(i) {
  return {
    left: `${Math.random() * 100}%`,
    top:  `${Math.random() * 100}%`,
    animationDelay: `${i * 0.3}s`,
    animationDuration: `${3 + Math.random() * 4}s`
  }
}
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: radial-gradient(ellipse at 20% 50%, #0d1b38 0%, #0d1117 60%);
  position: relative;
  overflow: hidden;
}
.login-bg { position: absolute; inset: 0; }
.particle {
  position: absolute;
  width: 3px; height: 3px;
  background: rgba(0,212,255,0.4);
  border-radius: 50%;
  animation: float linear infinite;
}
@keyframes float {
  0%   { transform: translateY(100vh) scale(0); opacity: 0; }
  10%  { opacity: 1; }
  90%  { opacity: 1; }
  100% { transform: translateY(-100px)  scale(1); opacity: 0; }
}
.login-card {
  position: relative;
  z-index: 1;
  width: 420px;
  padding: 48px 40px;
  background: rgba(255,255,255,0.05);
  border: 1px solid rgba(0,212,255,0.2);
  border-radius: 20px;
  backdrop-filter: blur(20px);
  box-shadow: 0 20px 60px rgba(0,0,0,0.5), 0 0 40px rgba(0,212,255,0.05);
}
.login-header { text-align: center; margin-bottom: 36px; }
.title-icon { font-size: 48px; color: #00d4ff; margin-bottom: 12px; }
.title {
  font-size: 22px;
  font-weight: 700;
  color: #e8f0fe;
  margin-bottom: 8px;
  letter-spacing: 1px;
}
.subtitle { font-size: 13px; color: rgba(232,240,254,0.4); }
.login-form :deep(.el-input__wrapper) {
  background: rgba(0,0,0,0.3);
  border-color: rgba(0,212,255,0.2);
}
.login-form :deep(.el-input__inner) { color: #e8f0fe; }
.login-btn {
  width: 100%;
  height: 48px;
  font-size: 16px;
  background: linear-gradient(135deg, #00d4ff, #005f8a);
  border: none;
  border-radius: 10px;
  letter-spacing: 2px;
}
.login-btn:hover {
  background: linear-gradient(135deg, #33deff, #007aad);
  transform: translateY(-1px);
  box-shadow: 0 8px 20px rgba(0,212,255,0.3);
}
.login-hint { text-align: center; color: rgba(232,240,254,0.3); font-size: 12px; margin-top: -8px; }
</style>
