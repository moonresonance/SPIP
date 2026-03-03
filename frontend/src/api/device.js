import request from '@/utils/request'

export const getDevicePage = (params) => request.get('/device/page', { params })
export const getDeviceList = () => request.get('/device/list')
export const getDeviceById = (id) => request.get(`/device/${id}`)
export const addDevice = (data) => request.post('/device', data)
export const updateDevice = (id, data) => request.put(`/device/${id}`, data)
export const deleteDevice = (id) => request.delete(`/device/${id}`)
export const updateStatus = (id, status) => request.put(`/device/${id}/status`, null, { params: { status } })
export const getDeviceStats = () => request.get('/device/statistics')
export const getDeviceTypes = () => request.get('/device/types')
