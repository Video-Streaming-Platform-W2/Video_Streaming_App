import api, { responseData } from './api'

export const getCurrentUser = async () => responseData(await api.get('/api/user/me'))
export const getProfiles = async () => responseData(await api.get('/api/user/profiles'))
export const createProfile = async (body) => responseData(await api.post('/api/user/profiles', body))
export const updateProfile = async (profileId, body) => responseData(await api.put(`/api/user/profiles/${profileId}`, body))
export const uploadProfilePhoto = async (profileId, file) => {
  const formData = new FormData()
  formData.append('file', file)
  return responseData(await api.post(`/api/user/profiles/${profileId}/photo`, formData))
}
export const getProfilePhoto = async (profileId) => {
  const response = await api.get(`/api/user/profiles/${profileId}/photo`, { responseType: 'blob' })
  return response.data
}
export const deleteProfile = async (profileId) => responseData(await api.delete(`/api/user/profiles/${profileId}`))
