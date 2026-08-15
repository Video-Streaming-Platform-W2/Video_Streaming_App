import api, { responseData } from './api'

export const saveWatchProgress = async (profileId, body) => responseData(await api.post(`/api/user/profiles/${profileId}/history`, body))
export const getContinueWatching = async (profileId) => responseData(await api.get(`/api/user/profiles/${profileId}/continue-watching`))
export const likeVideo = async (profileId, videoId) => responseData(await api.post(`/api/user/profiles/${profileId}/likes/${videoId}`))
export const unlikeVideo = async (profileId, videoId) => responseData(await api.put(`/api/user/profiles/${profileId}/likes/${videoId}/unlike`))
export const getLikeCount = async (videoId) => responseData(await api.get(`/api/user/videos/${videoId}/likes/count`))
export const saveReview = async (profileId, body) => responseData(await api.post(`/api/user/profiles/${profileId}/reviews`, body))
export const saveSearch = async (profileId, query) => responseData(await api.post(`/api/user/profiles/${profileId}/search-history`, null, { params: { query } }))
export const getSearchHistory = async (profileId) => responseData(await api.get(`/api/user/profiles/${profileId}/search-history`))
export const startStreamingSession = async (profileId, body) => responseData(await api.post(`/api/user/profiles/${profileId}/streaming-sessions`, body))
export const endStreamingSession = async (sessionId) => responseData(await api.put(`/api/user/streaming-sessions/${sessionId}/end`))
export const heartbeatStreamingSession = async (sessionId) => responseData(await api.put(`/api/user/streaming-sessions/${sessionId}/heartbeat`))
export const getStreamingSessions = async (profileId) => responseData(await api.get(`/api/user/profiles/${profileId}/streaming-sessions`))
export const shareVideo = async (profileId, body) => responseData(await api.post(`/api/user/profiles/${profileId}/shares`, body))
export const getShares = async (profileId) => responseData(await api.get(`/api/user/profiles/${profileId}/shares`))
export const getNotifications = async () => responseData(await api.get('/api/user/notifications'))
export const markNotificationRead = async (notificationId) => responseData(await api.put(`/api/user/notifications/${notificationId}/read`))

export async function loadProtectedMedia(mediaUrl, sessionId) {
  try {
    const response = await api.get(mediaUrl, {
      responseType: 'blob', timeout: 120000,
      headers: { 'X-Streaming-Session-Id': sessionId },
    })
    return URL.createObjectURL(response.data)
  } catch (error) {
    const payload = error.response?.data
    if (payload instanceof Blob && payload.type.includes('json')) {
      try {
        const decoded = JSON.parse(await payload.text())
        error.mediaMessage = decoded.message
      } catch { /* Preserve the original Axios error when the response is not valid JSON. */ }
    }
    throw error
  }
}
