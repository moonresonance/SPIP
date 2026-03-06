import request from '@/utils/request'

export const getLoadTrend = (params) => request.get('/analysis/load-trend', { params })
export const getPowerQuality = (params) => request.get('/analysis/power-quality', { params })
export const getTotalEnergy = (params) => request.get('/analysis/total-energy', { params })
export const getOverview = () => request.get('/dashboard/overview')
export const getDashboardTrend = () => request.get('/dashboard/trend')

