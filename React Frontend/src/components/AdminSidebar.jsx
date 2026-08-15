import { CreditCard, Film, Folder, Gauge, Layers3, LogOut, PlaySquare, ReceiptText, UserRound, Users, X } from 'lucide-react'
import { NavLink, useNavigate } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'
import ThemeToggleButton from './ThemeToggleButton'

export default function AdminSidebar({ open = false, onClose = () => undefined }) {
  const { logout } = useAuth()
  const navigate = useNavigate()
  const links = [
    ['/admin', Gauge, 'Dashboard'], ['/admin/videos', Film, 'Videos'], ['/admin/categories', Folder, 'Categories'],
    ['/admin/series', Layers3, 'Series'], ['/admin/plans', CreditCard, 'Plans'], ['/admin/users', Users, 'Users'],
    ['/admin/subscriptions', ReceiptText, 'Subscriptions'], ['/admin/payments', CreditCard, 'Payments'],
    ['/admin/streaming', PlaySquare, 'Streaming'], ['/admin/profile', UserRound, 'Profile'],
  ]
  return (
    <aside className={open ? 'admin-sidebar open' : 'admin-sidebar'}>
      <div className="admin-sidebar-header">
        <NavLink to="/admin" className="brand" onClick={onClose}><span className="brand-mark"><Film size={20} /></span><span>FrameHouse</span></NavLink>
        <button className="admin-sidebar-close" onClick={onClose} aria-label="Close admin navigation"><X size={20} /></button>
      </div>
      <p className="sidebar-label">Administration</p>
      <nav>{links.map(([to, Icon, label]) => <NavLink key={to} to={to} end={to === '/admin'} onClick={onClose}><Icon size={18} /><span>{label}</span></NavLink>)}</nav>
      <div className="sidebar-actions"><ThemeToggleButton /><button className="sidebar-logout" onClick={() => { logout(); navigate('/login') }}><LogOut size={18} /> Logout</button></div>
    </aside>
  )
}
