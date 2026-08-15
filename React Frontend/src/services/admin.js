import api, { dedupedGet, responseData } from './api'

export const getAdminCategories = async () => responseData(await dedupedGet('/api/admin/categories'))
export const createCategory = async (body) => responseData(await api.post('/api/admin/categories', body))
export const updateCategoryStatus = async (categoryId, status) => responseData(await api.put(`/api/admin/categories/${categoryId}/status`, null, { params: { status } }))
export const uploadFile = async (file, onUploadProgress) => {
  const formData = new FormData()
  formData.append('file', file)
  return responseData(await api.post('/api/admin/uploads', formData, { onUploadProgress }))
}
export const uploadImage = async (kind, file, onUploadProgress) => {
  const formData = new FormData()
  formData.append('file', file)
  return responseData(await api.post(`/api/admin/uploads/images/${kind}`, formData, { onUploadProgress }))
}
export const getAdminVideos = async () => responseData(await dedupedGet('/api/admin/videos'))
export const getAdminVideo = async (videoId) => responseData(await dedupedGet(`/api/admin/videos/${videoId}`))
export const getAdminVideoCategories = async (videoId) => responseData(await dedupedGet(`/api/admin/videos/${videoId}/categories`))
export const getAdminVideoSeasons = async (videoId) => responseData(await dedupedGet(`/api/admin/videos/${videoId}/seasons`))
export const getAdminSeasonEpisodes = async (seasonId) => responseData(await dedupedGet(`/api/admin/seasons/${seasonId}/episodes`))
export const loadAdminPreviewMedia = async (videoId, episodeId) => {
  const response = await api.get(`/api/admin/videos/${videoId}/preview-media`, {
    params: episodeId ? { episodeId } : undefined,
    responseType: 'blob',
  })
  return URL.createObjectURL(response.data)
}
export const createVideo = async (body) => responseData(await api.post('/api/admin/videos', body))
export const updateVideo = async (videoId, body) => responseData(await api.put(`/api/admin/videos/${videoId}`, body))
export const removeVideo = async (videoId) => responseData(await api.delete(`/api/admin/videos/${videoId}`))
export const createSeason = async (body) => responseData(await api.post('/api/admin/seasons', body))
export const createEpisode = async (body) => responseData(await api.post('/api/admin/episodes', body))
export const createPlan = async (body) => responseData(await api.post('/api/admin/plans', body))
export const getAdminPlans = async () => responseData(await dedupedGet('/api/admin/plans'))
export const updatePlan = async (planId, body) => responseData(await api.put(`/api/admin/plans/${planId}`, body))
export const updatePlanStatus = async (planId, status) => responseData(await api.put(`/api/admin/plans/${planId}/status`, null, { params: { status } }))
export const updateReviewStatus = async (reviewId, status) => responseData(await api.put(`/api/admin/reviews/${reviewId}/status`, null, { params: { status } }))
export const getAdminUsers = async () => responseData(await dedupedGet('/api/admin/users'))
export const updateUserStatus = async (userId, status) => responseData(await api.put(`/api/admin/users/${userId}/status`, null, { params: { status } }))
export const getAdminSubscriptions = async () => responseData(await dedupedGet('/api/admin/subscriptions'))
export const getAdminPayments = async () => responseData(await dedupedGet('/api/admin/payments'))
export const getAdminStreamingSessions = async () => responseData(await dedupedGet('/api/admin/streaming-sessions'))
