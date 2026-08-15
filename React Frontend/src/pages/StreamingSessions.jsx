import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { toast } from 'react-toastify'
import EmptyState from '../components/EmptyState'
import Loading from '../components/Loading'
import StatusBadge from '../components/StatusBadge'
import { useProfile } from '../context/ProfileContext'
import { getStreamingSessions } from '../services/activity'
import { getErrorMessage } from '../services/api'

export default function StreamingSessions() {
  const { selectedProfile } = useProfile()
  const [items, setItems] = useState([])
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    async function load() {
      if (!selectedProfile) { setLoading(false); return }
      try { setItems(await getStreamingSessions(selectedProfile.profileId)) }
      catch (error) { toast.error(getErrorMessage(error)) }
      finally { setLoading(false) }
    }
    load()
  }, [selectedProfile])

  if (!selectedProfile) return <div className="page-content"><EmptyState title="Choose a profile" action={<Link className="button primary" to="/profiles">Choose profile</Link>} /></div>
  return <div className="page-content"><div className="page-heading"><div><p className="eyebrow">Devices and playback</p><h1>Streaming activity</h1></div></div>{loading ? <Loading /> : items.length ? <div className="data-table-wrap"><table className="data-table"><thead><tr><th>Session</th><th>Video</th><th>Episode</th><th>Device</th><th>Last activity</th><th>Ended</th><th>Status</th></tr></thead><tbody>{items.map((item) => <tr key={item.sessionId}><td>#{item.sessionId}</td><td>#{item.videoId}</td><td>{item.episodeId ? `#${item.episodeId}` : 'Movie'}</td><td>{item.deviceName}</td><td>{item.lastActivityAt ? new Date(item.lastActivityAt).toLocaleString() : ''}</td><td>{item.endedAt ? new Date(item.endedAt).toLocaleString() : '-'}</td><td><StatusBadge value={item.sessionStatus} /></td></tr>)}</tbody></table></div> : <EmptyState title="No streaming sessions" />}</div>
}
