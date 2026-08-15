const DEVICE_ID_KEY = 'framehouse-device-id'
const ACTIVE_SESSION_KEY = 'framehouse-active-streaming-session'
const endingSessions = new Set()

function fallbackUuid() {
  return `web-${Date.now()}-${Math.random().toString(36).slice(2)}`
}

export function getDeviceId() {
  let deviceId = localStorage.getItem(DEVICE_ID_KEY)
  if (!deviceId) {
    deviceId = globalThis.crypto?.randomUUID?.() || fallbackUuid()
    localStorage.setItem(DEVICE_ID_KEY, deviceId)
  }
  return deviceId
}

export function rememberStreamingSession(sessionId) {
  sessionStorage.setItem(ACTIVE_SESSION_KEY, String(sessionId))
}

export function readStreamingSession() {
  const value = Number(sessionStorage.getItem(ACTIVE_SESSION_KEY))
  return Number.isInteger(value) && value > 0 ? value : null
}

export function forgetStreamingSession(sessionId) {
  if (!sessionId || readStreamingSession() === Number(sessionId)) {
    sessionStorage.removeItem(ACTIVE_SESSION_KEY)
  }
}

export function claimStreamingSessionEnd(sessionId) {
  const normalizedId = Number(sessionId)
  if (!Number.isInteger(normalizedId) || normalizedId < 1 || endingSessions.has(normalizedId)) return false
  endingSessions.add(normalizedId)
  forgetStreamingSession(normalizedId)
  return true
}
