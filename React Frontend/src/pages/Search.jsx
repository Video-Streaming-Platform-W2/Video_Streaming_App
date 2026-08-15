import { Clock3, Search as SearchIcon } from 'lucide-react'
import { useEffect, useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import { toast } from 'react-toastify'
import EmptyState from '../components/EmptyState'
import Loading from '../components/Loading'
import VideoCard from '../components/VideoCard'
import { useProfile } from '../context/ProfileContext'
import { saveSearch } from '../services/activity'
import { getErrorMessage } from '../services/api'
import { searchVideos } from '../services/content'
import { addToWatchlist } from '../services/watchlist'

export default function Search() {
  const [params] = useSearchParams()
  const [query, setQuery] = useState(params.get('q') || '')
  const [results, setResults] = useState([])
  const [loading, setLoading] = useState(false)
  const [searched, setSearched] = useState(false)
  const { selectedProfile } = useProfile()
  const profileId = selectedProfile?.profileId

  useEffect(() => {
    if (!query.trim()) { setResults([]); setSearched(false); return undefined }
    const timer = setTimeout(async () => {
      setLoading(true)
      try {
        const items = await searchVideos(query.trim())
        setResults(items || [])
        setSearched(true)
        if (profileId) await saveSearch(profileId, query.trim())
      } catch (error) { toast.error(getErrorMessage(error)) } finally { setLoading(false) }
    }, 500)
    return () => clearTimeout(timer)
  }, [query, profileId])

  async function onWatchlist(videoId) {
    if (!selectedProfile) return toast.info('Choose a profile first')
    try { await addToWatchlist(selectedProfile.profileId, videoId); toast.success('Added to watchlist') } catch (error) { toast.error(getErrorMessage(error)) }
  }

  return <div className="page-content search-page">
    <div className="page-heading"><div><p className="eyebrow">Find a title</p><h1>Search</h1></div><Link className="button secondary compact" to="/search-history"><Clock3 size={17} /> History</Link></div>
    <div className="large-search"><SearchIcon size={22} /><input autoFocus value={query} onChange={(e) => setQuery(e.target.value)} placeholder="Search published videos by title" /></div>
    {loading ? <Loading label="Searching" /> : searched && !results.length ? <EmptyState title="No matching videos" message={`No published title matched “${query}”.`} /> : <div className="video-grid">{results.map((video) => <VideoCard key={video.videoId} video={video} onWatchlist={onWatchlist} />)}</div>}
  </div>
}
