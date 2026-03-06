import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { login as apiLogin } from '@/api/auth'
import router from '@/router'

export const useAuthStore = defineStore('auth', () => {
    const token = ref(localStorage.getItem('token') || '')
    const userInfo = ref(JSON.parse(localStorage.getItem('userInfo') || '{}'))

    const isLoggedIn = computed(() => !!token.value)
    // 角色: ADMIN / OPERATOR / READONLY，默认 READONLY
    const role = computed(() => userInfo.value.role || 'READONLY')

    async function login(username, password) {
        const res = await apiLogin({ username, password })
        token.value = res.data.token
        userInfo.value = {
            userId: res.data.userId,
            username: res.data.username,
            realName: res.data.realName,
            role: res.data.role || 'READONLY'
        }
        localStorage.setItem('token', token.value)
        localStorage.setItem('userInfo', JSON.stringify(userInfo.value))
        return res
    }

    function logout() {
        token.value = ''
        userInfo.value = {}
        localStorage.removeItem('token')
        localStorage.removeItem('userInfo')
        router.push('/login')
    }

    return { token, userInfo, isLoggedIn, role, login, logout }
})

