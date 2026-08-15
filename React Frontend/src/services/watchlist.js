import api, { responseData } from './api'

export const getWatchlist = async (profileId) => responseData(await api.get(`/api/user/profiles/${profileId}/watchlist`))
export const addToWatchlist = async (profileId, videoId) => responseData(await api.post(`/api/user/profiles/${profileId}/watchlist/${videoId}`))
export const removeFromWatchlist = async (profileId, videoId) => responseData(await api.delete(`/api/user/profiles/${profileId}/watchlist/${videoId}`))
