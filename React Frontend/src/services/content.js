import api, { responseData } from './api'

export const getVideos = async () => responseData(await api.get('/api/content/videos'))
export const searchVideos = async (query) => responseData(await api.get('/api/content/videos/search', { params: { query } }))
export const getVideosByType = async (contentType) => responseData(await api.get(`/api/content/videos/type/${contentType}`))
export const getVideosByCategory = async (categoryId) => responseData(await api.get(`/api/content/categories/${categoryId}/videos`))
export const getVideo = async (videoId) => responseData(await api.get(`/api/content/videos/${videoId}`))
export const getVideoCategories = async (videoId) => responseData(await api.get(`/api/content/videos/${videoId}/categories`))
export const getVideoSeasons = async (videoId) => responseData(await api.get(`/api/content/videos/${videoId}/seasons`))
export const getSeasonEpisodes = async (seasonId) => responseData(await api.get(`/api/content/seasons/${seasonId}/episodes`))
export const getVideoReviews = async (videoId) => responseData(await api.get(`/api/content/videos/${videoId}/reviews`))
export const getCategories = async () => responseData(await api.get('/api/content/categories'))
export const getPlans = async () => responseData(await api.get('/api/content/plans'))
export const getRecommendations = async (profileId, limit = 20) => responseData(
  await api.get(`/api/user/profiles/${profileId}/recommendations`, { params: { limit } }),
)
