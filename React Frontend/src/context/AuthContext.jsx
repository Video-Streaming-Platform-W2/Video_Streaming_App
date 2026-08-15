import { createContext, useContext, useMemo, useState } from 'react'
import { clearStoredSession, readAuth, saveAuth } from '../utils/authStorage'

const AuthContext = createContext(null)

export function AuthProvider({ children }) {
  const [user, setUser] = useState(readAuth)

  function saveLogin(authData, rememberMe) {
    setUser(saveAuth(authData, rememberMe))
  }

  function logout() {
    clearStoredSession()
    setUser(null)
  }

  const value = useMemo(() => ({
    user,
    setUser,
    saveLogin,
    logout,
    isAuthenticated: Boolean(user?.token),
    role: user?.role,
  }), [user])

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export const useAuth = () => useContext(AuthContext)
