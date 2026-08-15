import { Eye, EyeOff, Film } from 'lucide-react'
import { useState } from 'react'
import { Link, Navigate, useNavigate } from 'react-router-dom'
import { toast } from 'react-toastify'
import Loading from '../components/Loading'
import ThemeToggleButton from '../components/ThemeToggleButton'
import { useAuth } from '../context/AuthContext'
import { useProfile } from '../context/ProfileContext'
import { loginUser } from '../services/auth'
import { getErrorMessage } from '../services/api'

export default function Login() {
  const [form, setForm] = useState({ email: '', password: '' })
  const [showPassword, setShowPassword] = useState(false)
  const [rememberMe, setRememberMe] = useState(false)
  const [submitting, setSubmitting] = useState(false)
  const { isAuthenticated, role, saveLogin } = useAuth()
  const { selectedProfile, profileInitialized, refreshProfiles, selectProfile } = useProfile()
  const navigate = useNavigate()

  if (isAuthenticated && role === 'USER' && !profileInitialized) return <Loading label="Restoring your profile" />
  if (isAuthenticated) return <Navigate to={role === 'ADMIN' ? '/admin' : selectedProfile ? '/home' : '/profiles'} replace />

  async function onSubmit(event) {
    event.preventDefault()
    if (!form.email.trim() || !form.password) return toast.error('Enter your email and password')
    setSubmitting(true)
    try {
      const authData = await loginUser(form.email.trim(), form.password)
      saveLogin(authData, rememberMe)
      toast.success(`Welcome back, ${authData.fullName}`)
      if (authData.role === 'ADMIN') {
        navigate('/admin')
        return
      }
      try {
        const profiles = await refreshProfiles()
        const defaultProfile = profiles.find((profile) => profile.defaultProfile === true)
        if (defaultProfile) selectProfile(defaultProfile)
        navigate(defaultProfile ? '/home' : '/profiles')
      } catch (profileError) {
        toast.error(getErrorMessage(profileError))
        navigate('/profiles')
      }
    } catch (error) {
      toast.error(getErrorMessage(error))
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <main className="auth-page">
      <ThemeToggleButton className="auth-theme-toggle" />
      <section className="auth-story">
        <div className="brand auth-brand"><span className="brand-mark"><Film size={21} /></span><span>FrameHouse</span></div>
        <div><p className="eyebrow">Your screen. Your stories.</p><h1>Press play on something worth remembering.</h1><p>Explore films, series and documentaries through one focused viewing space.</p></div>
      </section>
      <section className="auth-form-panel">
        <form className="auth-form" onSubmit={onSubmit}>
          <div><p className="eyebrow">Welcome back</p><h2>Sign in</h2><p className="muted">Use your viewer or administrator account.</p></div>
          <label>Email<input type="email" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} placeholder="you@example.com" autoComplete="email" /></label>
          <label>Password<span className="password-field"><input type={showPassword ? 'text' : 'password'} value={form.password} onChange={(e) => setForm({ ...form, password: e.target.value })} placeholder="Minimum 8 characters" autoComplete="current-password" /><button type="button" onClick={() => setShowPassword(!showPassword)} title={showPassword ? 'Hide password' : 'Show password'}>{showPassword ? <EyeOff size={18} /> : <Eye size={18} />}</button></span></label>
          <label className="checkbox-row"><input type="checkbox" checked={rememberMe} onChange={(e) => setRememberMe(e.target.checked)} /> Remember me</label>
          <button className="button primary wide" disabled={submitting}>{submitting ? 'Signing in...' : 'Sign in'}</button>
          <p className="form-switch">New to FrameHouse? <Link to="/register">Create an account</Link></p>
        </form>
      </section>
    </main>
  )
}
