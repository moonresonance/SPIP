import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '@/store/auth'

const routes = [
    {
        path: '/login',
        name: 'Login',
        component: () => import('@/views/Login.vue'),
        meta: { requiresAuth: false, title: '登录' }
    },
    {
        path: '/',
        component: () => import('@/layouts/MainLayout.vue'),
        redirect: '/dashboard',
        meta: { requiresAuth: true },
        children: [
            {
                path: 'dashboard',
                name: 'Dashboard',
                component: () => import('@/views/Dashboard.vue'),
                meta: { title: '可视化大屏', icon: 'DataBoard' }
            },
            {
                path: 'monitor',
                name: 'Monitor',
                component: () => import('@/views/Monitor.vue'),
                meta: { title: '实时监控', icon: 'Monitor' }
            },
            {
                path: 'device',
                name: 'Device',
                component: () => import('@/views/Device.vue'),
                meta: { title: '设备管理', icon: 'Setting' }
            },
            {
                path: 'alarm',
                name: 'Alarm',
                component: () => import('@/views/Alarm.vue'),
                meta: { title: '告警管理', icon: 'Bell' }
            },
            {
                path: 'alarm-rule',
                name: 'AlarmRule',
                component: () => import('@/views/AlarmRuleManage.vue'),
                meta: { title: '告警规则', icon: 'WarnTriangleFilled' }
            },
            {
                path: 'iot-gateway',
                name: 'IotGateway',
                component: () => import('@/views/IotGateway.vue'),
                meta: { title: 'IoT 网关', icon: 'Connection' }
            },
            {
                path: 'analysis',
                name: 'Analysis',
                component: () => import('@/views/Analysis.vue'),
                meta: { title: '数据分析', icon: 'TrendCharts' }
            },
            {
                path: 'report',
                name: 'Report',
                component: () => import('@/views/Report.vue'),
                meta: { title: '报表中心', icon: 'Document' }
            },
            {
                path: 'system',
                name: 'System',
                component: () => import('@/views/System.vue'),
                meta: { title: '系统管理', icon: 'Tools' }
            },
            {
                path: 'role-manage',
                name: 'RoleManage',
                component: () => import('@/views/RoleManage.vue'),
                meta: { title: '角色管理', icon: 'UserFilled' }
            }
        ]
    }
]

const router = createRouter({
    history: createWebHistory(),
    routes
})

router.beforeEach((to, from, next) => {
    const authStore = useAuthStore()
    if (to.meta.requiresAuth !== false && !authStore.token) {
        next({ path: '/login', query: { redirect: to.fullPath } })
    } else {
        document.title = (to.meta.title || '智能配电监控系统') + ' - 智能配电监控系统'
        next()
    }
})

export default router
