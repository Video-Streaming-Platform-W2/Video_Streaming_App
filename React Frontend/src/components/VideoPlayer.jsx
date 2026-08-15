import {
  CircleAlert,
  LoaderCircle,
  Maximize,
  Minimize,
  Pause,
  PictureInPicture2,
  Play,
  RotateCcw,
  RotateCw,
  RefreshCw,
  Settings,
  Volume2,
  VolumeX,
} from 'lucide-react'
import { forwardRef, useCallback, useEffect, useRef, useState } from 'react'

const playbackRates = [0.25, 0.5, 0.75, 1, 1.25, 1.5, 1.75, 2]

function formatTime(seconds) {
  if (!Number.isFinite(seconds) || seconds < 0) return '0:00'
  const value = Math.floor(seconds)
  const hours = Math.floor(value / 3600)
  const minutes = Math.floor((value % 3600) / 60)
  const remainingSeconds = value % 60
  return hours
    ? `${hours}:${String(minutes).padStart(2, '0')}:${String(remainingSeconds).padStart(2, '0')}`
    : `${minutes}:${String(remainingSeconds).padStart(2, '0')}`
}

const VideoPlayer = forwardRef(function VideoPlayer({
  src,
  title,
  poster,
  autoPlay = false,
  initialTime = 0,
  onProgress,
  onUserPause,
  onEnded,
}, forwardedRef) {
  const containerRef = useRef(null)
  const videoRef = useRef(null)
  const controlsTimerRef = useRef(null)
  const [playing, setPlaying] = useState(false)
  const [currentTime, setCurrentTime] = useState(0)
  const [duration, setDuration] = useState(0)
  const [buffered, setBuffered] = useState(0)
  const [volume, setVolume] = useState(1)
  const [muted, setMuted] = useState(false)
  const [buffering, setBuffering] = useState(true)
  const [showControls, setShowControls] = useState(true)
  const [settingsOpen, setSettingsOpen] = useState(false)
  const [playbackRate, setPlaybackRate] = useState(1)
  const [fullscreen, setFullscreen] = useState(false)
  const [playbackError, setPlaybackError] = useState('')
  const [pipSupported] = useState(() => Boolean(document.pictureInPictureEnabled))

  const assignVideoRef = useCallback((node) => {
    videoRef.current = node
    if (typeof forwardedRef === 'function') forwardedRef(node)
    else if (forwardedRef) forwardedRef.current = node
  }, [forwardedRef])

  const revealControls = useCallback(() => {
    setShowControls(true)
    if (controlsTimerRef.current) window.clearTimeout(controlsTimerRef.current)
    if (videoRef.current && !videoRef.current.paused && !settingsOpen) {
      controlsTimerRef.current = window.setTimeout(() => setShowControls(false), 2600)
    }
  }, [settingsOpen])

  useEffect(() => () => {
    if (controlsTimerRef.current) window.clearTimeout(controlsTimerRef.current)
  }, [])

  useEffect(() => {
    function onFullscreenChange() {
      setFullscreen(document.fullscreenElement === containerRef.current)
    }
    document.addEventListener('fullscreenchange', onFullscreenChange)
    return () => document.removeEventListener('fullscreenchange', onFullscreenChange)
  }, [])

  const seekBy = useCallback((seconds) => {
    const video = videoRef.current
    if (!video || !Number.isFinite(video.duration)) return
    video.currentTime = Math.min(video.duration, Math.max(0, video.currentTime + seconds))
    revealControls()
  }, [revealControls])

  const togglePlayback = useCallback(async () => {
    const video = videoRef.current
    if (!video) return
    if (video.paused) {
      try { await video.play() } catch { setPlaying(false) }
    } else {
      video.pause()
      onUserPause?.()
    }
    revealControls()
  }, [onUserPause, revealControls])

  const toggleMute = useCallback(() => {
    const video = videoRef.current
    if (!video) return
    video.muted = !video.muted
    setMuted(video.muted)
    revealControls()
  }, [revealControls])

  const toggleFullscreen = useCallback(async () => {
    try {
      if (document.fullscreenElement) await document.exitFullscreen()
      else await containerRef.current?.requestFullscreen()
    } catch { /* The browser may reject fullscreen outside a user gesture. */ }
  }, [])

  const togglePictureInPicture = useCallback(async () => {
    const video = videoRef.current
    if (!video || !pipSupported) return
    try {
      if (document.pictureInPictureElement) await document.exitPictureInPicture()
      else await video.requestPictureInPicture()
    } catch { /* Picture-in-picture availability can change at runtime. */ }
  }, [pipSupported])

  useEffect(() => {
    function onKeyDown(event) {
      const target = event.target
      if (target instanceof HTMLInputElement || target instanceof HTMLTextAreaElement || target instanceof HTMLSelectElement) return
      const key = event.key.toLowerCase()
      if (key === ' ' || key === 'k') { event.preventDefault(); togglePlayback() }
      else if (key === 'j') seekBy(-10)
      else if (key === 'l') seekBy(10)
      else if (key === 'arrowleft') { event.preventDefault(); seekBy(-5) }
      else if (key === 'arrowright') { event.preventDefault(); seekBy(5) }
      else if (key === 'arrowup' || key === 'arrowdown') {
        event.preventDefault()
        const video = videoRef.current
        if (!video) return
        video.volume = Math.min(1, Math.max(0, video.volume + (key === 'arrowup' ? 0.05 : -0.05)))
        video.muted = video.volume === 0
        setVolume(video.volume)
        setMuted(video.muted)
        revealControls()
      } else if (key === 'm') toggleMute()
      else if (key === 'f') toggleFullscreen()
      else if (/^[0-9]$/.test(key)) {
        const video = videoRef.current
        if (video?.duration) video.currentTime = video.duration * Number(key) / 10
      }
    }
    window.addEventListener('keydown', onKeyDown)
    return () => window.removeEventListener('keydown', onKeyDown)
  }, [revealControls, seekBy, toggleFullscreen, toggleMute, togglePlayback])

  function onLoadedMetadata() {
    const video = videoRef.current
    if (!video) return
    const requestedTime = Number(initialTime)
    if (requestedTime > 0 && requestedTime < video.duration - 2) video.currentTime = requestedTime
    setDuration(video.duration || 0)
    setCurrentTime(video.currentTime || 0)
    setPlaybackError('')
    setBuffering(false)
    if (autoPlay) video.play().catch(() => setPlaying(false))
  }

  function updateTimeline() {
    const video = videoRef.current
    if (!video) return
    setCurrentTime(video.currentTime || 0)
    setDuration(video.duration || 0)
    let bufferedEnd = 0
    for (let index = 0; index < video.buffered.length; index += 1) {
      if (video.buffered.start(index) <= video.currentTime + 0.5) bufferedEnd = video.buffered.end(index)
    }
    setBuffered(video.duration ? Math.min(100, bufferedEnd / video.duration * 100) : 0)
    onProgress?.(video)
  }

  function changeVolume(event) {
    const value = Number(event.target.value)
    const video = videoRef.current
    if (!video) return
    video.volume = value
    video.muted = value === 0
    setVolume(value)
    setMuted(video.muted)
  }

  function changePlaybackRate(rate) {
    if (videoRef.current) videoRef.current.playbackRate = rate
    setPlaybackRate(rate)
    setSettingsOpen(false)
    revealControls()
  }

  function handleDoubleClick(event) {
    const bounds = containerRef.current?.getBoundingClientRect()
    if (!bounds) return
    const position = (event.clientX - bounds.left) / bounds.width
    if (position < 0.4) seekBy(-10)
    else if (position > 0.6) seekBy(10)
    else toggleFullscreen()
  }

  async function retryPlayback() {
    const video = videoRef.current
    if (!video) return
    setPlaybackError('')
    setBuffering(true)
    video.load()
    try { await video.play() } catch { /* The media error event supplies the useful failure reason. */ }
  }

  function handleMediaError() {
    const code = videoRef.current?.error?.code
    const message = code === 2
      ? 'The video connection was interrupted.'
      : code === 3
        ? 'This video could not be decoded.'
        : code === 4
          ? 'This video format is not supported by the browser.'
          : 'The video could not be loaded.'
    setPlaybackError(message)
    setBuffering(false)
    setPlaying(false)
    setShowControls(true)
  }

  const progress = duration ? currentTime / duration * 100 : 0
  return (
    <div
      ref={containerRef}
      className={`youtube-player ${showControls || !playing ? 'controls-visible' : ''}`}
      onMouseMove={revealControls}
      onMouseLeave={() => { if (playing && !settingsOpen) setShowControls(false) }}
      onTouchStart={revealControls}
      onDoubleClick={handleDoubleClick}
      tabIndex="0"
      aria-label={`${title || 'Video'} player`}
    >
      <video
        ref={assignVideoRef}
        src={src}
        poster={poster}
        playsInline
        preload="metadata"
        controls={false}
        onContextMenu={(event) => event.preventDefault()}
        onClick={togglePlayback}
        onLoadedMetadata={onLoadedMetadata}
        onTimeUpdate={updateTimeline}
        onProgress={updateTimeline}
        onDurationChange={updateTimeline}
        onPlay={() => { setPlaying(true); setBuffering(false); revealControls() }}
        onPause={() => { setPlaying(false); setShowControls(true) }}
        onWaiting={() => setBuffering(true)}
        onPlaying={() => setBuffering(false)}
        onCanPlay={() => setBuffering(false)}
        onError={handleMediaError}
        onEnded={() => { setPlaying(false); setShowControls(true); onEnded?.() }}
      />

      {buffering && !playbackError && <div className="player-buffering" aria-label="Buffering"><LoaderCircle className="spin" size={42} /></div>}
      {playbackError && <div className="player-media-error"><CircleAlert size={38} /><strong>Playback could not start</strong><span>{playbackError}</span><button type="button" onClick={retryPlayback}><RefreshCw size={17} /> Retry</button></div>}
      {!playing && !buffering && !playbackError && (
        <button className="player-center-play" type="button" onClick={togglePlayback} aria-label="Play">
          <Play size={34} fill="currentColor" />
        </button>
      )}

      <div className="player-controls" onClick={(event) => event.stopPropagation()}>
        <div className="player-progress-wrap">
          <div className="player-buffered" style={{ width: `${buffered}%` }} />
          <div className="player-played" style={{ width: `${progress}%` }} />
          <input
            className="player-progress"
            type="range"
            min="0"
            max={duration || 0}
            step="0.1"
            value={Math.min(currentTime, duration || 0)}
            onChange={(event) => {
              if (videoRef.current) videoRef.current.currentTime = Number(event.target.value)
              setCurrentTime(Number(event.target.value))
            }}
            aria-label="Seek video"
          />
        </div>
        <div className="player-control-row">
          <div className="player-control-group">
            <button type="button" onClick={togglePlayback} title={playing ? 'Pause (K)' : 'Play (K)'} aria-label={playing ? 'Pause' : 'Play'}>
              {playing ? <Pause size={22} fill="currentColor" /> : <Play size={22} fill="currentColor" />}
            </button>
            <button type="button" onClick={() => seekBy(-10)} title="Back 10 seconds (J)" aria-label="Back 10 seconds"><RotateCcw size={20} /></button>
            <button type="button" onClick={() => seekBy(10)} title="Forward 10 seconds (L)" aria-label="Forward 10 seconds"><RotateCw size={20} /></button>
            <div className="player-volume">
              <button type="button" onClick={toggleMute} title="Mute (M)" aria-label={muted ? 'Unmute' : 'Mute'}>
                {muted || volume === 0 ? <VolumeX size={21} /> : <Volume2 size={21} />}
              </button>
              <input type="range" min="0" max="1" step="0.05" value={muted ? 0 : volume} onChange={changeVolume} aria-label="Volume" />
            </div>
            <span className="player-time">{formatTime(currentTime)} / {formatTime(duration)}</span>
          </div>
          <div className="player-control-group">
            <div className="player-settings">
              <button
                type="button"
                className={settingsOpen ? 'active' : ''}
                onClick={() => { setSettingsOpen((value) => !value); setShowControls(true) }}
                title="Playback settings"
                aria-label="Playback settings"
                aria-expanded={settingsOpen}
              ><Settings size={21} /></button>
              {settingsOpen && <div className="player-settings-menu"><strong>Playback speed</strong>{playbackRates.map((rate) => <button type="button" className={rate === playbackRate ? 'selected' : ''} key={rate} onClick={() => changePlaybackRate(rate)}>{rate === 1 ? 'Normal' : `${rate}x`}</button>)}</div>}
            </div>
            {pipSupported && <button type="button" onClick={togglePictureInPicture} title="Picture in picture" aria-label="Picture in picture"><PictureInPicture2 size={21} /></button>}
            <button type="button" onClick={toggleFullscreen} title="Fullscreen (F)" aria-label={fullscreen ? 'Exit fullscreen' : 'Enter fullscreen'}>
              {fullscreen ? <Minimize size={22} /> : <Maximize size={22} />}
            </button>
          </div>
        </div>
      </div>
    </div>
  )
})

export default VideoPlayer
