import { Filter } from 'lucide-react'
import { useEffect, useState } from 'react'
import { toast } from 'react-toastify'
import { useSearchParams } from 'react-router-dom'
import EmptyState from '../components/EmptyState'
import Loading from '../components/Loading'
import VideoCard from '../components/VideoCard'
import { useProfile } from '../context/ProfileContext'
import { getErrorMessage } from '../services/api'
import { getCategories, getVideos, getVideosByCategory, getVideosByType } from '../services/content'
import { addToWatchlist } from '../services/watchlist'

export default function Browse({ contentType, categoriesMode = false }) {
  const [videos, setVideos] = useState([])
  const [categories, setCategories] = useState([])
  const [selectedCategory, setSelectedCategory] = useState('')
  const [loading, setLoading] = useState(true)
  const { selectedProfile } = useProfile()
  const profileId = selectedProfile?.profileId
  const [searchParams, setSearchParams] = useSearchParams()

  useEffect(() => {
    async function load() {
      setLoading(true)
      try {
        if (categoriesMode) {
          const categoryData = await getCategories()
          setCategories(categoryData || [])
          if (categoryData?.length) {
            const requestedId = searchParams.get('category')
            const initialCategory = categoryData.find((category) => String(category.categoryId) === requestedId) || categoryData[0]
            setSelectedCategory(String(initialCategory.categoryId))
            setVideos(await getVideosByCategory(initialCategory.categoryId))
          } else setVideos([])
        } else {
          setVideos(contentType ? await getVideosByType(contentType) : await getVideos())
        }
      } catch (error) { toast.error(getErrorMessage(error)) } finally { setLoading(false) }
    }
    load()
  }, [contentType, categoriesMode, searchParams, profileId])

  function changeCategory(categoryId) {
    setSelectedCategory(categoryId)
    setSearchParams({ category: categoryId })
  }

  async function onWatchlist(videoId) {
    if (!selectedProfile) return toast.info('Choose a profile first')
    try { await addToWatchlist(selectedProfile.profileId, videoId); toast.success('Added to watchlist') } catch (error) { toast.error(getErrorMessage(error)) }
  }

  const headings = { MOVIE: 'Movies', WEB_SERIES: 'Web series' }
  const heading = categoriesMode ? 'Browse by category' : headings[contentType] || 'Browse all'
  return <div className="page-content">
    <div className="page-heading"><div><p className="eyebrow">Catalogue</p><h1>{heading}</h1><p>Explore movies and series available to watch.</p></div>
      {categoriesMode && <label className="filter-control"><Filter size={17} /><select value={selectedCategory} onChange={(e) => changeCategory(e.target.value)}>{categories.map((category) => <option key={category.categoryId} value={category.categoryId}>{category.categoryName}</option>)}</select></label>}
    </div>
    {loading ? <Loading label="Loading catalogue" /> : videos.length ? <div className="video-grid">{videos.map((video) => <VideoCard key={video.videoId} video={video} onWatchlist={onWatchlist} />)}</div> : <EmptyState title="No videos found" message="There are no published titles in this section." />}
  </div>
}
