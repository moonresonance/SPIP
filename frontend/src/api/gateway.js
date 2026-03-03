import request from '@/utils/request'

// IoT 网关 API
export const getGatewayList = (params) => request.get('/gateway/list', { params })
export const addGateway = (data) => request.post('/gateway', data)
export const updateGateway = (id, data) => request.put(`/gateway/${id}`, data)
export const deleteGateway = (id) => request.delete(`/gateway/${id}`)
export const toggleGateway = (id, status) => request.put(`/gateway/${id}/status`, null, { params: { status } })
