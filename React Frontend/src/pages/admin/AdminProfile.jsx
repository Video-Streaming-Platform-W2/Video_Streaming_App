import { Mail, ShieldCheck, UserRound } from 'lucide-react'
import ThemeToggleButton from '../../components/ThemeToggleButton'
import { useAuth } from '../../context/AuthContext'

export default function AdminProfile() {
  const { user } = useAuth()
  return <div className="page-content narrow admin-profile-page">
    <div className="admin-heading"><div><p className="eyebrow">Administrator</p><h1>{user.fullName}</h1><p>Account and interface preferences.</p></div><ThemeToggleButton /></div>
    <section className="account-summary">
      <div className="account-avatar"><UserRound size={34} /></div>
      <div><span>Email</span><p><Mail size={16} /> {user.email}</p></div>
      <div><span>Role</span><p><ShieldCheck size={16} /> {user.role}</p></div>
      <div><span>Theme</span><p>Uses the same saved theme as login and the main application.</p></div>
    </section>
  </div>
}
