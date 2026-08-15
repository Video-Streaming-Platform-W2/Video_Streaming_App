import { ArrowLeft, Film } from 'lucide-react'
import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { toast } from 'react-toastify'
import ThemeToggleButton from '../components/ThemeToggleButton'
import { registerUser } from '../services/auth'
import { getErrorMessage } from '../services/api'

export default function Register() {
  const [form, setForm] = useState({ fullName: '', email: '', mobile: '', password: '', confirmPassword: '' })
  const [submitting, setSubmitting] = useState(false)
  const navigate = useNavigate()

  function setField(field, value) { setForm({ ...form, [field]: value }) }

  async function onSubmit(event) {
    event.preventDefault()
    if (Object.values(form).some((value) => !value.trim())) return toast.error('Complete every field')
    if (!/^\S+@\S+\.\S+$/.test(form.email)) return toast.error('Enter a valid email address')
    if (form.password.length < 8) return toast.error('Password must contain at least 8 characters')
    if (form.password !== form.confirmPassword) return toast.error('Passwords do not match')
    setSubmitting(true)
    try {
      await registerUser(form.fullName.trim(), form.email.trim(), form.mobile.trim(), form.password)
      toast.success('Account created. Sign in to continue.')
      navigate('/login')
    } catch (error) {
      toast.error(getErrorMessage(error))
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <main className="auth-page">
      <ThemeToggleButton className="auth-theme-toggle" />
      <section className="auth-story compact">
        <div className="brand auth-brand"><span className="brand-mark"><Film size={21} /></span><span>FrameHouse</span></div>
        <div><p className="eyebrow">Create your account</p><h1>One membership, room for every profile.</h1><p>Build watchlists, continue where you left off and keep each viewer’s history separate.</p></div>
      </section>
      <section className="auth-form-panel">
        <form className="auth-form register-form" onSubmit={onSubmit}>
          <Link className="back-link" to="/login"><ArrowLeft size={16} /> Back to sign in</Link>
          <div><h2>Register</h2><p className="muted">All fields are required.</p></div>
          <div className="form-grid two">
            <label>Full name<input value={form.fullName} onChange={(e) => setField('fullName', e.target.value)} /></label>
            <label>Mobile<input type="tel" value={form.mobile} onChange={(e) => setField('mobile', e.target.value)} /></label>
          </div>
          <label>Email<input type="email" value={form.email} onChange={(e) => setField('email', e.target.value)} /></label>
          <div className="form-grid two">
            <label>Password<input type="password" value={form.password} onChange={(e) => setField('password', e.target.value)} /></label>
            <label>Confirm password<input type="password" value={form.confirmPassword} onChange={(e) => setField('confirmPassword', e.target.value)} /></label>
          </div>
          <button className="button primary wide" disabled={submitting}>{submitting ? 'Creating account...' : 'Create account'}</button>
        </form>
      </section>
    </main>
  )
}
