import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { toast } from 'react-toastify'
import EmptyState from '../components/EmptyState'
import Loading from '../components/Loading'
import PosterImage from '../components/PosterImage'
import { useProfile } from '../context/ProfileContext'
import { getContinueWatching } from '../services/activity'
import { getErrorMessage } from '../services/api'
import { getVideo } from '../services/content'

export default function ContinueWatching() {
  const { selectedProfile } = useProfile()
  const [items, setItems] = useState([])
  const [loading, setLoading] = useState(true)
  useEffect(() => { async function load() { if (!selectedProfile) { setLoading(false); return } try { const history = await getContinueWatching(selectedProfile.profileId); const enriched = await Promise.all(history.map(async (item) => ({ ...item, video: await getVideo(item.videoId) }))); setItems(enriched) } catch (error) { toast.error(getErrorMessage(error)) } finally { setLoading(false) } } load() }, [selectedProfile])
  if (!selectedProfile) return <div className="page-content"><EmptyState title="Choose a profile" action={<Link className="button primary" to="/profiles">Choose profile</Link>} /></div>
  return <div className="page-content"><div className="page-heading"><div><p className="eyebrow">Pick up where you left off</p><h1>Continue watching</h1></div></div>{loading ? <Loading /> : items.length ? <div className="history-grid">{items.map((item) => { const percent = item.totalSeconds ? Math.min(100, Math.round(item.watchedSeconds / item.totalSeconds * 100)) : 0; return <Link key={item.historyId} className="history-card" to={`/watch/${item.videoId}${item.episodeId ? `?episodeId=${item.episodeId}` : ''}`} state={{ watchedSeconds: item.watchedSeconds }}><PosterImage source={item.video.thumbnailName} alt={item.video.title} /><div><h2>{item.video.title}</h2><p>{item.completed ? 'Completed' : `${percent}% watched`}</p><div className="progress-track"><span style={{ width: `${percent}%` }} /></div></div></Link> })}</div> : <EmptyState title="No viewing history" message="Start a video and your progress will appear here." />}</div>
}
