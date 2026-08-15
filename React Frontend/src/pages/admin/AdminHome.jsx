import { CreditCard, Film, PlaySquare, ReceiptText, RefreshCw, Users } from 'lucide-react'
import { useEffect, useState } from 'react'
import EmptyState from '../../components/EmptyState'
import Loading from '../../components/Loading'
import { getAdminPayments, getAdminStreamingSessions, getAdminSubscriptions, getAdminUsers, getAdminVideos } from '../../services/admin'
import { showErrorToast } from '../../services/api'

export default function AdminHome() {
  const [counts, setCounts] = useState(null)
  const [loading, setLoading] = useState(true)
  const [loadFailed, setLoadFailed] = useState(false)
  const [reloadKey, setReloadKey] = useState(0)

  useEffect(() => {
    let active = true

    async function load() {
      setLoading(true)
      setLoadFailed(false)
      try {
        const [users, videos, subscriptions, payments, sessions] = await Promise.all([
          getAdminUsers(),
          getAdminVideos(),
          getAdminSubscriptions(),
          getAdminPayments(),
          getAdminStreamingSessions(),
        ])
        if (active) {
          setCounts({
            users: users.length,
            videos: videos.length,
            subscriptions: subscriptions.length,
            payments: payments.length,
            sessions: sessions.length,
          })
        }
      } catch (error) {
        if (active) {
          setLoadFailed(true)
          showErrorToast(error)
        }
      } finally {
        if (active) setLoading(false)
      }
    }

    load()
    return () => { active = false }
  }, [reloadKey])

  if (loading) return <Loading label="Loading dashboard" />
  if (loadFailed || !counts) {
    return <EmptyState title="Dashboard could not be loaded" message="Check your session and try loading the dashboard again." action={<button className="button primary" onClick={() => setReloadKey((value) => value + 1)}><RefreshCw size={17} /> Retry</button>} />
  }
  const cards = [[Users, 'Users', counts.users], [Film, 'Videos', counts.videos], [ReceiptText, 'Subscriptions', counts.subscriptions], [CreditCard, 'Payments', counts.payments], [PlaySquare, 'Streaming sessions', counts.sessions]]
  return <div><div className="admin-heading"><div><p className="eyebrow">Overview</p><h1>Admin dashboard</h1><p>Counts are calculated from the existing administration APIs.</p></div></div><div className="stat-grid">{cards.map(([Icon, label, count]) => <article className="stat-card" key={label}><Icon size={21} /><span>{label}</span><strong>{count}</strong></article>)}</div><section className="admin-note"><h2>Content operations</h2><p>Upload media first, then attach the returned protected URL when creating a movie or episode. Only published media can be played by subscribed users.</p></section></div>
}
