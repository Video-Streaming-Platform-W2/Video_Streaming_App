import { useCallback, useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { toast } from 'react-toastify'
import EmptyState from '../components/EmptyState'
import Loading from '../components/Loading'
import VideoCard from '../components/VideoCard'
import { useProfile } from '../context/ProfileContext'
import { getErrorMessage } from '../services/api'
import { getVideo } from '../services/content'
import { getWatchlist, removeFromWatchlist } from '../services/watchlist'

export default function Watchlist() {
  const { selectedProfile } = useProfile()
  const [videos, setVideos] = useState([])
  const [loading, setLoading] = useState(true)
  const load = useCallback(async function load() {
    if (!selectedProfile) { setLoading(false); return }
    setLoading(true)
    try { const items = await getWatchlist(selectedProfile.profileId); setVideos(await Promise.all(items.map((item) => getVideo(item.videoId)))) } catch (error) { toast.error(getErrorMessage(error)) } finally { setLoading(false) }
  }, [selectedProfile])
  useEffect(() => { load() }, [load])
  async function remove(videoId) { try { await removeFromWatchlist(selectedProfile.profileId, videoId); toast.success('Removed from watchlist'); await load() } catch (error) { toast.error(getErrorMessage(error)) } }
  if (!selectedProfile) return <div className="page-content"><EmptyState title="Choose a profile" message="Watchlists belong to a viewer profile." action={<Link className="button primary" to="/profiles">Choose profile</Link>} /></div>
  return <div className="page-content"><div className="page-heading"><div><p className="eyebrow">Saved for later</p><h1>{selectedProfile.displayName}’s watchlist</h1></div></div>{loading ? <Loading /> : videos.length ? <div className="video-grid">{videos.map((video) => <div key={video.videoId}><VideoCard video={video} /><button className="text-button danger" onClick={() => remove(video.videoId)}>Remove</button></div>)}</div> : <EmptyState title="Your watchlist is empty" message="Add published titles from Home or Video Details." />}</div>
}
