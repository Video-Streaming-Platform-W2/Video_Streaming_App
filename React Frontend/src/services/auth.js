import api, { responseData } from './api'

export async function loginUser(email, password) {
  return responseData(await api.post('/api/auth/login', { email, password }))
}

export async function registerUser(fullName, email, mobile, password) {
  return responseData(await api.post('/api/auth/register', { fullName, email, mobile, password }))
}
