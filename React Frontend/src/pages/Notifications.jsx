import { Bell, CheckCheck } from 'lucide-react'
import { useEffect, useState } from 'react'
import { toast } from 'react-toastify'
import EmptyState from '../components/EmptyState'
import Loading from '../components/Loading'
import { getNotifications, markNotificationRead } from '../services/activity'
import { getErrorMessage } from '../services/api'

export default function Notifications() {
  const [items, setItems] = useState([])
  const [loading, setLoading] = useState(true)
  async function load() { setLoading(true); try { setItems(await getNotifications()) } catch (error) { toast.error(getErrorMessage(error)) } finally { setLoading(false) } }
  useEffect(() => { load() }, [])
  async function markRead(id) { try { await markNotificationRead(id); await load() } catch (error) { toast.error(getErrorMessage(error)) } }
  return <div className="page-content narrow"><div className="page-heading"><div><p className="eyebrow">Account updates</p><h1>Notifications</h1></div></div>{loading ? <Loading /> : items.length ? <div className="notification-list">{items.map((item) => <article key={item.notificationId} className={item.status === 'UNREAD' ? 'notification unread' : 'notification'}><div className="notification-icon"><Bell size={18} /></div><div><div className="notification-top"><span>{item.notificationType}</span><time>{item.createdAt ? new Date(item.createdAt).toLocaleString() : ''}</time></div><p>{item.message}</p></div>{item.status === 'UNREAD' && <button className="icon-button" onClick={() => markRead(item.notificationId)} title="Mark as read"><CheckCheck size={18} /></button>}</article>)}</div> : <EmptyState title="No notifications available" />}</div>
}
