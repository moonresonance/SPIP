import request from '@/utils/request'

export const getAlarmPage = (params) => request.get('/alarm/records/page', { params })
export const getUnhandledCount = () => request.get('/alarm/records/unhandled-count')
export const getTodayStats = () => request.get('/alarm/records/today-stats')
export const confirmAlarm = (id) => request.put(`/alarm/records/${id}/confirm`)
export const handleAlarm = (id, params) => request.put(`/alarm/records/${id}/handle`, null, { params })
export const closeAlarm = (id) => request.put(`/alarm/records/${id}/close`)

export const getRuleList = () => request.get('/alarm/rules')
export const addRule = (data) => request.post('/alarm/rules', data)
export const updateRule = (id, data) => request.put(`/alarm/rules/${id}`, data)
export const deleteRule = (id) => request.delete(`/alarm/rules/${id}`)
export const toggleRule = (id, enabled) => request.put(`/alarm/rules/${id}/toggle`, null, { params: { enabled } })
