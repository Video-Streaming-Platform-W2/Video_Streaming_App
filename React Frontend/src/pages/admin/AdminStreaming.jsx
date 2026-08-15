import { useEffect, useState } from 'react'
import EmptyState from '../../components/EmptyState'
import Loading from '../../components/Loading'
import StatusBadge from '../../components/StatusBadge'
import { getAdminStreamingSessions } from '../../services/admin'
import { showErrorToast } from '../../services/api'

export default function AdminStreaming() {
  const [items, setItems] = useState([])
  const [loading, setLoading] = useState(true)
  useEffect(() => {
    getAdminStreamingSessions().then(setItems)
      .catch(showErrorToast)
      .finally(() => setLoading(false))
  }, [])

  return <div>
    <div className="admin-heading"><div><p className="eyebrow">Playback operations</p><h1>Streaming activity</h1></div></div>
    {loading ? <Loading /> : items.length ? <div className="data-table-wrap"><table className="data-table"><thead><tr><th>Session</th><th>Subscription</th><th>Profile</th><th>Video</th><th>Episode</th><th>Device</th><th>Device ID</th><th>Last activity</th><th>Status</th></tr></thead><tbody>{items.map((item) => <tr key={item.sessionId}><td>#{item.sessionId}</td><td>{item.subscriptionId ? `#${item.subscriptionId}` : 'Free'}</td><td>#{item.profileId}</td><td>#{item.videoId}</td><td>{item.episodeId ? `#${item.episodeId}` : '-'}</td><td>{item.deviceName}<small>{item.ipAddress}</small></td><td className="url-cell" title={item.deviceId}>{item.deviceId}</td><td>{item.lastActivityAt ? new Date(item.lastActivityAt).toLocaleString() : ''}</td><td><StatusBadge value={item.sessionStatus} /></td></tr>)}</tbody></table></div> : <EmptyState title="No streaming sessions" />}
  </div>
}
