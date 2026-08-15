const AUTH_KEYS = ['token', 'userId', 'fullName', 'email', 'role']
const PROFILE_KEY = 'selectedProfile'

function clearKeys(storage, keys) {
  keys.forEach((key) => storage.removeItem(key))
}

function storageWithAuth() {
  if (sessionStorage.getItem('token')) return sessionStorage
  if (localStorage.getItem('token')) return localStorage
  return null
}

export function saveAuth(authData, rememberMe) {
  clearAuth()
  clearSelectedProfile()
  const storage = rememberMe ? localStorage : sessionStorage
  const storedAuth = {
    userId: authData.userId,
    fullName: authData.fullName,
    email: authData.email,
    role: authData.role,
    token: authData.token,
  }
  Object.entries(storedAuth).forEach(([key, value]) => storage.setItem(key, String(value)))
  return storedAuth
}

export function readAuth() {
  const storage = storageWithAuth()
  if (!storage) return null
  return {
    userId: Number(storage.getItem('userId')),
    fullName: storage.getItem('fullName'),
    email: storage.getItem('email'),
    role: storage.getItem('role'),
    token: storage.getItem('token'),
  }
}

export function clearAuth() {
  clearKeys(sessionStorage, AUTH_KEYS)
  clearKeys(localStorage, AUTH_KEYS)
}

export function saveSelectedProfile(profile) {
  const storage = storageWithAuth()
  if (!storage || !profile) return
  sessionStorage.removeItem(PROFILE_KEY)
  localStorage.removeItem(PROFILE_KEY)
  storage.setItem(PROFILE_KEY, JSON.stringify(profile))
}

export function readSelectedProfile() {
  const storage = storageWithAuth()
  if (!storage) return null
  try {
    return JSON.parse(storage.getItem(PROFILE_KEY))
  } catch {
    storage.removeItem(PROFILE_KEY)
    return null
  }
}

export function clearSelectedProfile() {
  sessionStorage.removeItem(PROFILE_KEY)
  localStorage.removeItem(PROFILE_KEY)
}

export function clearStoredSession() {
  clearAuth()
  clearSelectedProfile()
}
