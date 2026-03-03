import axios from 'axios'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '@/store/auth'

const request = axios.create({
    baseURL: '/api',
    timeout: 15000
})

// 请求拦截器：添加 JWT Token
request.interceptors.request.use(config => {
    const authStore = useAuthStore()
    if (authStore.token) {
        config.headers['Authorization'] = `Bearer ${authStore.token}`
    }
    return config
})

// 响应拦截器：统一错误处理
request.interceptors.response.use(
    response => {
        const res = response.data
        if (res.code !== 200) {
            ElMessage.error(res.msg || '请求失败')
            return Promise.reject(new Error(res.msg))
        }
        return res
    },
    error => {
        if (error.response?.status === 401) {
            const authStore = useAuthStore()
            authStore.logout()
            ElMessage.error('登录已过期，请重新登录')
        } else {
            ElMessage.error(error.response?.data?.msg || '网络请求失败')
        }
        return Promise.reject(error)
    }
)

export default request
