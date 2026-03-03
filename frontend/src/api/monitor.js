import request from '@/utils/request'

export const getLatestAll = () => request.get('/monitor/latest')
export const getLatestDevice = (deviceId) => request.get(`/monitor/latest/${deviceId}`)
export const getHistory = (deviceId, params) => request.get(`/monitor/history/${deviceId}`, { params })
export const getTodayEnergy = () => request.get('/monitor/today-energy')
export const pushData = (data) => request.post('/monitor/push', data)
