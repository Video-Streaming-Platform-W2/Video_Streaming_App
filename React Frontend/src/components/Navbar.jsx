import { Bell, ChevronDown, Film, LogOut, Menu, Search, UserRound, X } from 'lucide-react'
import { useState } from 'react'
import { NavLink, useNavigate } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'
import { useProfile } from '../context/ProfileContext'
import { useSubscription } from '../context/SubscriptionContext'
import { endStreamingSession } from '../services/activity'
import { claimStreamingSessionEnd, readStreamingSession } from '../utils/streamingDevice'
import ProfileAvatar from './ProfileAvatar'
import ThemeToggleButton from './ThemeToggleButton'

export default function Navbar() {
  const [open, setOpen] = useState(false)
  const { logout } = useAuth()
  const { selectedProfile, clearProfile } = useProfile()
  const { activePlan } = useSubscription()
  const navigate = useNavigate()

  async function onLogout() {
    const sessionId = readStreamingSession()
    if (sessionId && claimStreamingSessionEnd(sessionId)) {
      try { await endStreamingSession(sessionId) } catch { /* Stale cleanup remains the backend fallback. */ }
    }
    clearProfile()
    logout()
    navigate('/login')
  }

  const links = [
    ['/home', 'Home'], ['/movies', 'Movies'], ['/series', 'Series'], ['/categories', 'Categories'],
    ['/watchlist', 'Watchlist'], ['/continue-watching', 'Continue'], ['/subscriptions', 'Plans'],
  ]

  return (
    <header className="site-header">
      <NavLink to="/home" className="brand"><span className="brand-mark"><Film size={20} /></span><span>FrameHouse</span></NavLink>
      <button className="menu-button" onClick={() => setOpen(!open)} aria-label="Toggle navigation" aria-expanded={open}>{open ? <X /> : <Menu />}</button>
      <nav className={open ? 'main-nav open' : 'main-nav'}>
        {links.map(([to, label]) => <NavLink key={to} to={to} onClick={() => setOpen(false)}>{label}</NavLink>)}
      </nav>
      <div className="header-actions">
        {activePlan && <NavLink className="active-plan-pill" to="/my-subscriptions" title="View active subscription">{activePlan.planName}</NavLink>}
        <NavLink className="icon-button" to="/search" title="Search"><Search size={19} /></NavLink>
        <NavLink className="icon-button" to="/notifications" title="Notifications"><Bell size={19} /></NavLink>
        <ThemeToggleButton />
        <div className="profile-menu">
          <button className="profile-trigger" type="button">{selectedProfile ? <ProfileAvatar profile={selectedProfile} className="nav-avatar" /> : <UserRound size={18} />}<span>{selectedProfile?.displayName || 'Choose profile'}</span><ChevronDown size={15} /></button>
          <div className="profile-dropdown">
            <NavLink to="/profiles">Manage profiles</NavLink>
            <NavLink to="/account">Account</NavLink>
            <NavLink to="/my-subscriptions">My subscriptions</NavLink>
            <NavLink to="/payments">Payments</NavLink>
            <NavLink to="/search-history">Search history</NavLink>
            <NavLink to="/streaming-sessions">Streaming activity</NavLink>
            <button onClick={onLogout}><LogOut size={16} /> Logout</button>
          </div>
        </div>
      </div>
    </header>
  )
}
