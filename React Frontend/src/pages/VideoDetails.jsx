import { BookmarkPlus, Copy, ExternalLink, Play, Star, ThumbsUp } from 'lucide-react'
import { useCallback, useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { toast } from 'react-toastify'
import EmptyState from '../components/EmptyState'
import Loading from '../components/Loading'
import PosterImage, { useMediaSource } from '../components/PosterImage'
import StatusBadge from '../components/StatusBadge'
import { useAuth } from '../context/AuthContext'
import { useProfile } from '../context/ProfileContext'
import { getLikeCount, likeVideo, saveReview, shareVideo, unlikeVideo } from '../services/activity'
import { updateReviewStatus } from '../services/admin'
import { getErrorMessage } from '../services/api'
import { getCategories, getSeasonEpisodes, getVideo, getVideoCategories, getVideoReviews, getVideoSeasons } from '../services/content'
import { addToWatchlist } from '../services/watchlist'

export default function VideoDetails() {
  const { videoId } = useParams()
  const { role } = useAuth()
  const { selectedProfile } = useProfile()
  const [video, setVideo] = useState(null)
  const [categories, setCategories] = useState([])
  const [reviews, setReviews] = useState([])
  const [seasons, setSeasons] = useState([])
  const [episodes, setEpisodes] = useState({})
  const [likeCount, setLikeCount] = useState(0)
  const [liked, setLiked] = useState(false)
  const [review, setReview] = useState({ rating: 5, comment: '' })
  const [loading, setLoading] = useState(true)
  const [restricted, setRestricted] = useState('')
  const [profileMissing, setProfileMissing] = useState(false)
  const profileId = selectedProfile?.profileId
  const bannerSource = useMediaSource(video?.bannerName)

  const loadDetails = useCallback(async function loadDetails() {
    setLoading(true)
    setRestricted('')
    setProfileMissing(false)
    setVideo(null)
    if (role === 'USER' && !profileId) {
      setProfileMissing(true)
      setLoading(false)
      return
    }
    try {
      const [videoData, categoryLinks, allCategories, reviewData, count] = await Promise.all([
        getVideo(videoId), getVideoCategories(videoId), getCategories(), getVideoReviews(videoId), getLikeCount(videoId),
      ])
      setVideo(videoData)
      const categoryIds = new Set(categoryLinks.map((item) => item.categoryId))
      setCategories(allCategories.filter((item) => categoryIds.has(item.categoryId)))
      setReviews(reviewData || [])
      setLikeCount(count || 0)
      if (videoData.contentType === 'WEB_SERIES') {
        const seasonData = await getVideoSeasons(videoId)
        setSeasons(seasonData || [])
        const episodePairs = await Promise.all((seasonData || []).map(async (season) => [season.seasonId, await getSeasonEpisodes(season.seasonId)]))
        setEpisodes(Object.fromEntries(episodePairs))
      }
    } catch (error) {
      if (error.response?.status === 403) setRestricted(getErrorMessage(error))
      else toast.error(getErrorMessage(error))
    } finally { setLoading(false) }
  }, [videoId, profileId, role])

  useEffect(() => { loadDetails() }, [loadDetails])

  function requireProfile() {
    if (!selectedProfile) { toast.info('Choose a profile first'); return false }
    return true
  }

  async function toggleLike() {
    if (!requireProfile()) return
    try {
      if (liked) { await unlikeVideo(selectedProfile.profileId, video.videoId); setLikeCount(Math.max(0, likeCount - 1)) }
      else { await likeVideo(selectedProfile.profileId, video.videoId); setLikeCount(likeCount + 1) }
      setLiked(!liked)
    } catch (error) { toast.error(getErrorMessage(error)) }
  }

  async function addWatchlist() {
    if (!requireProfile()) return
    try { await addToWatchlist(selectedProfile.profileId, video.videoId); toast.success('Added to watchlist') } catch (error) { toast.error(getErrorMessage(error)) }
  }

  async function submitReview(event) {
    event.preventDefault()
    if (!requireProfile()) return
    try { await saveReview(selectedProfile.profileId, { videoId: video.videoId, rating: Number(review.rating), comment: review.comment }); toast.success('Review saved'); setReview({ rating: 5, comment: '' }); await loadDetails() } catch (error) { toast.error(getErrorMessage(error)) }
  }

  async function share() {
    if (!requireProfile()) return
    try {
      const result = await shareVideo(selectedProfile.profileId, { videoId: video.videoId, platform: 'COPY_LINK' })
      await navigator.clipboard.writeText(result.shareUrl)
      toast.success('Share link copied')
    } catch (error) { toast.error(getErrorMessage(error)) }
  }

  async function moderate(reviewId, status) {
    try { await updateReviewStatus(reviewId, status); toast.success('Review status updated'); await loadDetails() } catch (error) { toast.error(getErrorMessage(error)) }
  }

  if (loading) return <Loading label="Loading video details" />
  if (profileMissing) return <div className="page-content"><EmptyState title="Choose a profile" message="Select a viewer profile before opening video details." action={<Link className="button primary" to="/profiles">Choose profile</Link>} /></div>
  if (restricted) return <div className="page-content"><EmptyState title="Content unavailable" message={restricted} action={<div className="button-row"><Link className="button primary" to="/subscriptions">View plans</Link><Link className="button secondary" to="/home">Return to Home</Link></div>} /></div>
  if (!video) return null
  const backdrop = bannerSource || '/cinema-backdrop.png'
  return <div className="details-page">
    <section className="details-hero" style={{ backgroundImage: `linear-gradient(90deg, rgba(7,7,8,.97) 12%, rgba(7,7,8,.64) 62%, rgba(7,7,8,.92)), url(${backdrop})` }}>
      <div className="details-poster"><PosterImage source={video.thumbnailName} alt={video.title} /></div>
      <div className="details-copy"><p className="eyebrow">{video.contentType?.replaceAll('_', ' ')}</p><h1>{video.title}</h1><div className="details-meta">{[video.releaseYear, video.durationMinutes && `${video.durationMinutes} min`, video.language, video.ageRating].filter(Boolean).map((item) => <span key={item}>{item}</span>)}<span className={`access-badge ${(video.accessLevel || 'FREE').toLowerCase()}`}>{video.accessLevel || 'FREE'}</span></div><p>{video.description || 'No description available.'}</p><div className="tag-list">{categories.map((category) => <span key={category.categoryId}>{category.categoryName}</span>)}</div><div className="button-row"><Link className="button primary" to={`/watch/${video.videoId}`}><Play size={18} fill="currentColor" /> Play</Link>{/^https?:\/\//i.test(video.trailerUrl || '') && <a className="button secondary" href={video.trailerUrl} target="_blank" rel="noreferrer"><ExternalLink size={18} /> Trailer</a>}{role === 'USER' && <><button className="button secondary" onClick={addWatchlist}><BookmarkPlus size={18} /> Watchlist</button><button className={liked ? 'button secondary active' : 'button secondary'} onClick={toggleLike}><ThumbsUp size={18} /> {likeCount}</button><button className="button secondary" onClick={share}><Copy size={18} /> Share</button></>}</div></div>
    </section>
    <div className="page-content details-content">
      {seasons.map((season) => <section className="content-section" key={season.seasonId}><div className="section-heading"><h2>Season {season.seasonNumber}: {season.title}</h2><span>{episodes[season.seasonId]?.length || 0} episodes</span></div><div className="episode-list">{(episodes[season.seasonId] || []).map((episode) => <article key={episode.episodeId} className="episode-item"><div className="episode-number">{episode.episodeNumber}</div><div><h3>{episode.title}</h3><p>{episode.description || `${episode.durationMinutes} minutes`}</p></div><Link className="icon-button primary" to={`/watch/${video.videoId}?episodeId=${episode.episodeId}`} title="Play episode"><Play size={17} fill="currentColor" /></Link></article>)}</div></section>)}
      <section className="reviews-section"><div><div className="section-heading"><h2>Viewer reviews</h2><span>{reviews.length} reviews</span></div>{reviews.length ? <div className="review-list">{reviews.map((item) => <article key={item.reviewId} className="review-item"><div className="review-rating"><Star size={16} fill="currentColor" /> {item.rating}/5</div><p>{item.comment || 'No written comment.'}</p><small>{item.profileName || 'Viewer'} · {item.createdAt ? new Date(item.createdAt).toLocaleDateString() : 'Recently'}</small>{role === 'ADMIN' && <div className="button-row"><StatusBadge value={item.status} /><button className="button subtle compact" onClick={() => moderate(item.reviewId, item.status === 'VISIBLE' ? 'HIDDEN' : 'VISIBLE')}>{item.status === 'VISIBLE' ? 'Hide' : 'Show'}</button></div>}</article>)}</div> : <p className="muted">No reviews yet.</p>}</div>{role === 'USER' && <form className="review-form" onSubmit={submitReview}><h3>Write a review</h3><label>Rating<select value={review.rating} onChange={(e) => setReview({ ...review, rating: e.target.value })}>{[1, 2, 3, 4, 5].map((number) => <option key={number} value={number}>{number}</option>)}</select></label><label>Comment<textarea rows="4" value={review.comment} onChange={(e) => setReview({ ...review, comment: e.target.value })} /></label><button className="button primary">Submit review</button></form>}</section>
    </div>
  </div>
}
