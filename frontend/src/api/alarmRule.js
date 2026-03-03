import request from '@/utils/request'

// 告警规则 API
export const getAlarmRules = () => request.get('/alarm/rules')
export const addAlarmRule = (data) => request.post('/alarm/rules', data)
export const updateAlarmRule = (id, data) => request.put(`/alarm/rules/${id}`, data)
export const deleteAlarmRule = (id) => request.delete(`/alarm/rules/${id}`)
export const toggleAlarmRule = (id, enabled) => request.put(`/alarm/rules/${id}/toggle`, null, { params: { enabled } })
