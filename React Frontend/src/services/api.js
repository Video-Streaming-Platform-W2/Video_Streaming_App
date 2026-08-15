import axios from 'axios'
import { toast } from 'react-toastify'
import { config } from './config'
import { clearStoredSession, readAuth, readSelectedProfile } from '../utils/authStorage'

const api = axios.create({
  baseURL: config.baseUrl,
  timeout: 30000,
})

const inFlightGets = new Map()

export function dedupedGet(url, requestConfig) {
  const key = `${url}:${JSON.stringify(requestConfig?.params || {})}`
  const existing = inFlightGets.get(key)
  if (existing) return existing
  const request = api.get(url, requestConfig)
  inFlightGets.set(key, request)
  const clear = () => {
    if (inFlightGets.get(key) === request) inFlightGets.delete(key)
  }
  request.then(clear, clear)
  return request
}

api.interceptors.request.use((request) => {
  const auth = readAuth()
  if (auth?.token) {
    request.headers.Authorization = `Bearer ${auth.token}`
  }
  const url = request.url || ''
  const profileSensitive = url.startsWith('/api/content/videos')
    || url.startsWith('/api/content/categories/')
    || url.startsWith('/api/content/seasons/')
    || url.startsWith('/api/user/media/')
  if (auth?.role === 'USER' && profileSensitive) {
    const profile = readSelectedProfile()
    if (profile?.profileId) request.headers['X-Profile-Id'] = profile.profileId
  }
  return request
})

api.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response?.status === 401 && !window.location.pathname.startsWith('/login')) {
      clearStoredSession()
      window.location.assign('/login')
    }
    return Promise.reject(error)
  },
)

export function responseData(response) {
  if (!response.data?.success) {
    throw new Error(response.data?.message || 'Request failed')
  }
  return response.data.data
}

export function getErrorMessage(error) {
  const message = error.mediaMessage || error.response?.data?.message || error.message || 'Something went wrong'
  if (/JDBC exception|executing SQL|SQL \[|Unknown column/i.test(message)) {
    return 'Database operation failed. Please refresh and try again.'
  }
  return message
}

export function showErrorToast(error) {
  const message = getErrorMessage(error)
  toast.error(message, { toastId: `api-error:${message}` })
}

export default api
