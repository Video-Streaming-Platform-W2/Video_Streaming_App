import { ArrowLeft, ExternalLink, Film, LoaderCircle, Play } from 'lucide-react'
import { useEffect, useMemo, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import PosterImage, { useMediaSource } from '../../components/PosterImage'
import StatusBadge from '../../components/StatusBadge'
import VideoPlayer from '../../components/VideoPlayer'
import {
  getAdminSeasonEpisodes,
  getAdminVideo,
  getAdminVideoSeasons,
  loadAdminPreviewMedia,
} from '../../services/admin'
import { getErrorMessage, showErrorToast } from '../../services/api'

function isHttpUrl(value) {
  try {
    const url = new URL(value)
    return url.protocol === 'http:' || url.protocol === 'https:'
  } catch { return false }
}

export default function AdminVideoPreview() {
  const { videoId } = useParams()
  const [video, setVideo] = useState(null)
  const [seasons, setSeasons] = useState([])
  const [episodes, setEpisodes] = useState([])
  const [selectedEpisodeId, setSelectedEpisodeId] = useState(null)
  const [mediaSource, setMediaSource] = useState('')
  const [loading, setLoading] = useState(true)
  const [mediaLoading, setMediaLoading] = useState(false)
  const [mediaError, setMediaError] = useState('')
  const bannerSource = useMediaSource(video?.bannerName)
  const selectedEpisode = useMemo(
    () => episodes.find((item) => item.episodeId === selectedEpisodeId) || null,
    [episodes, selectedEpisodeId],
  )

  useEffect(() => {
    let active = true
    async function load() {
      try {
        const [videoData, seasonData] = await Promise.all([
          getAdminVideo(videoId),
          getAdminVideoSeasons(videoId),
        ])
        const episodeGroups = await Promise.all(
          (seasonData || []).map((season) => getAdminSeasonEpisodes(season.seasonId)),
        )
        if (!active) return
        setVideo(videoData)
        setSeasons(seasonData || [])
        setEpisodes(episodeGroups.flat())
      } catch (error) {
        if (active) showErrorToast(error)
      } finally {
        if (active) setLoading(false)
      }
    }
    load()
    return () => { active = false }
  }, [videoId])

  useEffect(() => {
    let active = true
    let objectUrl = ''
    async function loadMedia() {
      if (!video) return
      setMediaLoading(true)
      setMediaError('')
      setMediaSource('')
      const mediaUrl = selectedEpisode?.videoUrl || video.videoUrl
      if (!mediaUrl) {
        setMediaError('No video file is attached to this selection.')
        setMediaLoading(false)
        return
      }
      try {
        if (isHttpUrl(mediaUrl)) {
          if (active) setMediaSource(mediaUrl)
        } else {
          objectUrl = await loadAdminPreviewMedia(video.videoId, selectedEpisodeId)
          if (active) setMediaSource(objectUrl)
        }
      } catch (error) {
        if (active) setMediaError(getErrorMessage(error))
      } finally {
        if (active) setMediaLoading(false)
      }
    }
    loadMedia()
    return () => {
      active = false
      if (objectUrl) URL.revokeObjectURL(objectUrl)
    }
  }, [video, selectedEpisode, selectedEpisodeId])

  if (loading) return <div className="admin-preview-state"><LoaderCircle className="spin" size={28} /> Loading preview...</div>
  if (!video) return <div className="admin-preview-state">Video could not be loaded.</div>

  const playerTitle = selectedEpisode ? `${video.title}: ${selectedEpisode.title}` : video.title
  return <div className="admin-preview-page">
    <Link className="back-link" to="/admin/videos"><ArrowLeft size={16} /> Videos</Link>
    <div className="admin-heading">
      <div><p className="eyebrow">Admin-only playback test</p><h1>{playerTitle}</h1><p>This preview does not create watch history, streaming sessions, or subscription activity.</p></div>
      <div className="button-row"><StatusBadge value={selectedEpisode?.status || video.status} />{isHttpUrl(video.trailerUrl) && <a className="button secondary" href={video.trailerUrl} target="_blank" rel="noreferrer"><ExternalLink size={17} /> Trailer</a>}</div>
    </div>

    <section className="admin-preview-player">
      {mediaLoading && <div className="admin-preview-state"><LoaderCircle className="spin" size={28} /> Loading protected media...</div>}
      {!mediaLoading && mediaError && <div className="admin-preview-state error-state"><strong>Preview unavailable</strong><span>{mediaError}</span></div>}
      {!mediaLoading && mediaSource && <VideoPlayer key={`${video.videoId}:${selectedEpisodeId || 'main'}`} src={mediaSource} title={playerTitle} poster={bannerSource} />}
    </section>

    <div className="admin-preview-layout">
      <section className="admin-preview-info">
        <div className="admin-preview-poster"><PosterImage source={selectedEpisode?.thumbnailName || video.thumbnailName} alt={playerTitle} /></div>
        <div><div className="details-meta">{[video.contentType?.replaceAll('_', ' '), video.releaseYear, video.language, video.ageRating].filter(Boolean).map((item) => <span key={item}>{item}</span>)}<span className={`access-badge ${(video.accessLevel || 'FREE').toLowerCase()}`}>{video.accessLevel || 'FREE'}</span></div><p>{selectedEpisode?.description || video.description || 'No description available.'}</p></div>
      </section>

      {seasons.length > 0 && <section className="admin-preview-episodes"><div className="section-heading"><h2>Preview source</h2><span>{episodes.length} episodes</span></div><button className={selectedEpisodeId === null ? 'admin-episode-choice active' : 'admin-episode-choice'} onClick={() => setSelectedEpisodeId(null)}><Film size={18} /><span><strong>Main title video</strong><small>{video.status}</small></span><Play size={16} /></button>{seasons.map((season) => <div key={season.seasonId} className="admin-season-group"><h3>Season {season.seasonNumber}{season.title ? `: ${season.title}` : ''}</h3>{episodes.filter((episode) => episode.seasonId === season.seasonId).map((episode) => <button key={episode.episodeId} className={selectedEpisodeId === episode.episodeId ? 'admin-episode-choice active' : 'admin-episode-choice'} onClick={() => setSelectedEpisodeId(episode.episodeId)}><span className="episode-number">{episode.episodeNumber}</span><span><strong>{episode.title}</strong><small>{episode.status} · {episode.durationMinutes} min</small></span><Play size={16} /></button>)}</div>)}</section>}
    </div>
  </div>
}
