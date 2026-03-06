<template>
  <el-container class="main-layout">
    <!-- 侧边栏 -->
    <el-aside :width="collapsed ? '64px' : '220px'" class="sidebar">
      <div class="logo-area">
        <el-icon class="logo-icon"><Lightning /></el-icon>
        <span v-if="!collapsed" class="logo-text">智能配电</span>
      </div>
      <el-menu
        :router="true"
        :default-active="route.path"
        :collapse="collapsed"
        class="sidebar-menu"
        background-color="transparent"
        text-color="rgba(232,240,254,0.7)"
        active-text-color="#00d4ff"
      >
        <el-menu-item v-for="item in menuItems" :key="item.path" :index="item.path">
          <el-icon><component :is="item.icon" /></el-icon>
          <template #title>{{ item.title }}</template>
        </el-menu-item>
      </el-menu>
    </el-aside>

    <el-container>
      <!-- 顶部栏 -->
      <el-header class="header">
        <div class="header-left">
          <el-button link @click="collapsed = !collapsed">
            <el-icon size="20"><Fold v-if="!collapsed" /><Expand v-else /></el-icon>
          </el-button>
          <span class="page-title">{{ route.meta.title }}</span>
        </div>
        <div class="header-right">
          <el-badge :value="unhandledAlarms" :hidden="!unhandledAlarms" class="alarm-badge">
            <el-button link @click="$router.push('/alarm')">
              <el-icon size="20" :class="{'alarm-shake': unhandledAlarms > 0}"><Bell /></el-icon>
            </el-button>
          </el-badge>
          <span class="username">{{ authStore.userInfo.realName || authStore.userInfo.username }}</span>
          <el-button link @click="handleLogout" type="danger">
            <el-icon><SwitchButton /></el-icon> 退出
          </el-button>
        </div>
      </el-header>

      <!-- 主内容区 -->
      <el-main class="main-content" :style="{ padding: route.path === '/dashboard' ? '0' : '20px' }">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { useAuthStore } from '@/store/auth'
import { getUnhandledCount } from '@/api/alarm'
import { ElMessageBox } from 'element-plus'

const route = useRoute()
const authStore = useAuthStore()
const collapsed = ref(false)
const unhandledAlarms = ref(0)

// 全量菜单定义，roles 字段表示哪些角色可见（为空 = 所有人可见）
const ALL_MENUS = [
  { path: '/dashboard',   title: '可视化大屏', icon: 'DataBoard',         roles: ['ADMIN', 'OPERATOR', 'READONLY'] },
  { path: '/monitor',     title: '实时监控',   icon: 'Monitor',           roles: ['ADMIN', 'OPERATOR', 'READONLY'] },
  { path: '/device',      title: '设备管理',   icon: 'Setting',           roles: ['ADMIN', 'OPERATOR'] },
  { path: '/alarm',       title: '告警管理',   icon: 'Bell',              roles: ['ADMIN', 'OPERATOR'] },
  { path: '/alarm-rule',  title: '告警规则',   icon: 'WarnTriangleFilled',roles: ['ADMIN', 'OPERATOR'] },
  { path: '/iot-gateway', title: 'IoT 网关',   icon: 'Connection',        roles: ['ADMIN', 'OPERATOR'] },
  { path: '/analysis',    title: '数据分析',   icon: 'TrendCharts',       roles: ['ADMIN', 'OPERATOR', 'READONLY'] },
  { path: '/report',      title: '报表中心',   icon: 'Document',          roles: ['ADMIN', 'OPERATOR', 'READONLY'] },
  { path: '/system',      title: '系统管理',   icon: 'Tools',             roles: ['ADMIN'] },
  { path: '/role-manage', title: '角色管理',   icon: 'UserFilled',        roles: ['ADMIN'] },
]

// 根据当前用户角色动态过滤菜单
const menuItems = computed(() =>
  ALL_MENUS.filter(m => m.roles.includes(authStore.role))
)

async function loadAlarmCount() {
  try {
    const res = await getUnhandledCount()
    unhandledAlarms.value = res.data || 0
  } catch {}
}

async function handleLogout() {
  await ElMessageBox.confirm('确定要退出系统吗？', '提示', { type: 'warning' })
  authStore.logout()
}

onMounted(() => {
  loadAlarmCount()
  setInterval(loadAlarmCount, 30000)
})
</script>

<style scoped>
.main-layout { height: 100vh; overflow: hidden; background: #0d1117; }

.sidebar {
  background: linear-gradient(180deg, #0d1527 0%, #0d1117 100%);
  border-right: 1px solid rgba(0,212,255,0.15);
  transition: width 0.3s;
  overflow: hidden;
}
.logo-area {
  height: 64px;
  display: flex;
  align-items: center;
  padding: 0 20px;
  gap: 10px;
  border-bottom: 1px solid rgba(0,212,255,0.1);
}
.logo-icon { font-size: 28px; color: #00d4ff; }
.logo-text { font-size: 16px; font-weight: 700; color: #00d4ff; letter-spacing: 1px; }
.sidebar-menu { border: none; }

.header {
  height: 64px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 20px;
  background: rgba(13,17,23,0.9);
  border-bottom: 1px solid rgba(0,212,255,0.1);
  backdrop-filter: blur(10px);
}
.header-left { display: flex; align-items: center; gap: 12px; }
.page-title  { font-size: 16px; font-weight: 600; color: #e8f0fe; }
.header-right{ display: flex; align-items: center; gap: 16px; }
.username    { color: rgba(232,240,254,0.7); font-size: 14px; }
.alarm-badge { cursor: pointer; }
.alarm-shake { animation: shake 0.5s infinite; color: #ff4d4f !important; }
@keyframes shake {
  0%, 100% { transform: rotate(0deg); }
  25% { transform: rotate(-15deg); }
  75% { transform: rotate(15deg); }
}

.main-content {
  background: #0d1117;
  overflow-y: auto;
  padding: 20px;
}
</style>
