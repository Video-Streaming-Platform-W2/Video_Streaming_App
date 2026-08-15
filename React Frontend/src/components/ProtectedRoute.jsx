import { Navigate, Outlet, useLocation } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'
import { useProfile } from '../context/ProfileContext'
import Loading from './Loading'

export function ProtectedRoute() {
  const { isAuthenticated } = useAuth()
  const location = useLocation()
  return isAuthenticated ? <Outlet /> : <Navigate to="/login" replace state={{ from: location }} />
}

export function UserRoute() {
  const { role } = useAuth()
  return role === 'USER' ? <Outlet /> : <Navigate to="/admin" replace />
}

export function AdminRoute() {
  const { role } = useAuth()
  return role === 'ADMIN' ? <Outlet /> : <Navigate to="/home" replace />
}

export function ProfileRoute() {
  const { role } = useAuth()
  const { selectedProfile, profilesLoading, profileInitialized } = useProfile()
  if (role !== 'USER') return <Navigate to="/admin" replace />
  if (profilesLoading || !profileInitialized) return <Loading label="Restoring your profile" />
  return selectedProfile ? <Outlet /> : <Navigate to="/profiles" replace />
}
