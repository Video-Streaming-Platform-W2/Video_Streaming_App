import { ArrowLeft, LoaderCircle } from 'lucide-react'
import { useEffect, useRef, useState } from 'react'
import { Link, useLocation, useParams, useSearchParams } from 'react-router-dom'
import { toast } from 'react-toastify'
import VideoPlayer from '../components/VideoPlayer'
import { useProfile } from '../context/ProfileContext'
import { endStreamingSession, heartbeatStreamingSession, loadProtectedMedia, saveWatchProgress, startStreamingSession } from '../services/activity'
import { getErrorMessage } from '../services/api'
import { getSeasonEpisodes, getVideo, getVideoSeasons } from '../services/content'
import { claimStreamingSessionEnd, getDeviceId, rememberStreamingSession } from '../utils/streamingDevice'

export default function Player() {
  const { videoId } = useParams()
  const [params] = useSearchParams()
  const episodeId = params.get('episodeId') ? Number(params.get('episodeId')) : null
  const location = useLocation()
  const { selectedProfile } = useProfile()
  const videoRef = useRef(null)
  const sessionIdRef = useRef(null)
  const playbackRunRef = useRef(0)
  const lastSavedRef = useRef(0)
  const lastProgressRef = useRef(null)
  const leavingRef = useRef(false)
  const [title, setTitle] = useState('Loading title')
  const [mediaSource, setMediaSource] = useState('')
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    let objectUrl = ''
    let heartbeatTimer = null
    let active = true
    leavingRef.current = false
    lastProgressRef.current = null
    lastSavedRef.current = 0
    const runId = ++playbackRunRef.current

    async function preparePlayer() {
      if (!selectedProfile) { setError('Choose a profile before starting playback.'); setLoading(false); return }
      try {
        const video = await getVideo(videoId)
        let mediaUrl = video.videoUrl
        let displayTitle = video.title
        if (episodeId) {
          const seasons = await getVideoSeasons(videoId)
          for (const season of seasons) {
            const items = await getSeasonEpisodes(season.seasonId)
            const episode = items.find((item) => item.episodeId === episodeId)
            if (episode) { mediaUrl = episode.videoUrl; displayTitle = `${video.title}: ${episode.title}`; break }
          }
        }
        const session = await startStreamingSession(selectedProfile.profileId, {
          videoId: Number(videoId), episodeId,
          deviceName: `${navigator.platform || 'Web'} browser`, deviceId: getDeviceId(),
        })
        if (!active || runId !== playbackRunRef.current) {
          if (claimStreamingSessionEnd(session.sessionId)) endStreamingSession(session.sessionId).catch(() => undefined)
          return
        }
        sessionIdRef.current = session.sessionId
        rememberStreamingSession(session.sessionId)
        heartbeatTimer = window.setInterval(() => {
          if (sessionIdRef.current === session.sessionId) heartbeatStreamingSession(session.sessionId).catch(() => undefined)
        }, 45000)
        if (mediaUrl.startsWith('/api/user/media/')) objectUrl = await loadProtectedMedia(mediaUrl, session.sessionId)
        if (active && runId === playbackRunRef.current) { setTitle(displayTitle); setMediaSource(objectUrl || mediaUrl) }
      } catch (requestError) {
        const sessionId = sessionIdRef.current
        if (sessionId) {
          sessionIdRef.current = null
          if (claimStreamingSessionEnd(sessionId)) endStreamingSession(sessionId).catch(() => undefined)
        }
        if (active && runId === playbackRunRef.current) setError(getErrorMessage(requestError))
      } finally {
        if (active && runId === playbackRunRef.current) setLoading(false)
      }
    }

    preparePlayer()
    return () => {
      active = false
      leavingRef.current = true
      if (heartbeatTimer) window.clearInterval(heartbeatTimer)
      if (selectedProfile && lastProgressRef.current) {
        saveWatchProgress(selectedProfile.profileId, lastProgressRef.current).catch(() => undefined)
      }
      if (objectUrl) URL.revokeObjectURL(objectUrl)
      const sessionId = sessionIdRef.current
      if (sessionId) {
        sessionIdRef.current = null
        if (claimStreamingSessionEnd(sessionId)) endStreamingSession(sessionId).catch(() => undefined)
      }
    }
  }, [videoId, episodeId, selectedProfile])

  function progressBody() {
    const player = videoRef.current
    return { videoId: Number(videoId), episodeId, watchedSeconds: Math.floor(player?.currentTime || 0), totalSeconds: Math.floor(player?.duration || 0) }
  }

  async function saveProgress(force = false, silent = false) {
    if (!selectedProfile || !videoRef.current?.duration) return
    const current = Math.floor(videoRef.current.currentTime)
    const body = progressBody()
    lastProgressRef.current = body
    if (!force && current - lastSavedRef.current < 15) return
    lastSavedRef.current = current
    try { await saveWatchProgress(selectedProfile.profileId, body) }
    catch (requestError) {
      if (!silent && !leavingRef.current && requestError.code !== 'ERR_CANCELED') {
        toast.error(getErrorMessage(requestError))
      }
    }
  }

  async function finishPlayback() {
    await saveProgress(true)
    const sessionId = sessionIdRef.current
    if (sessionId) {
      sessionIdRef.current = null
      if (claimStreamingSessionEnd(sessionId)) await endStreamingSession(sessionId)
    }
  }

  if (loading) return <div className="player-state"><LoaderCircle className="spin" size={30} /><p>Preparing secure playback...</p></div>
  if (error) return <div className="player-state error-state"><h1>Playback unavailable</h1><p>{error}</p><Link className="button secondary" to={`/video/${videoId}`}><ArrowLeft size={17} /> Back to details</Link></div>
  return <main className="player-page"><div className="player-topbar"><Link to={`/video/${videoId}`}><ArrowLeft size={19} /></Link><div><p>Now playing</p><h1>{title}</h1></div></div><VideoPlayer ref={videoRef} src={mediaSource} title={title} autoPlay initialTime={location.state?.watchedSeconds || 0} onProgress={() => saveProgress(false, true)} onUserPause={() => saveProgress(true)} onEnded={finishPlayback} /></main>
}
