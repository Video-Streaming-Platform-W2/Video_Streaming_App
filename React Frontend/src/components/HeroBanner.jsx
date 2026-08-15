import { Info, Play } from 'lucide-react'
import { Link } from 'react-router-dom'
import { useMediaSource } from './PosterImage'

export default function HeroBanner({ video }) {
  const resolvedBanner = useMediaSource(video?.bannerName)
  if (!video) return null
  const background = `url(${resolvedBanner || '/cinema-backdrop.png'})`
  return (
    <section className="hero-banner" style={{ backgroundImage: `linear-gradient(90deg, rgba(10,7,15,.96) 7%, rgba(10,7,15,.68) 56%, rgba(10,7,15,.9)), linear-gradient(0deg, rgba(10,7,15,.88), transparent 54%), ${background}` }}>
      <div className="hero-content">
        <p className="eyebrow">Now on FrameHouse</p>
        <h1>{video.title}</h1>
        <p className="hero-meta">{[video.contentType?.replaceAll('_', ' '), video.releaseYear, video.ageRating].filter(Boolean).join(' / ')}</p>
        <p className="hero-description">{video.description || 'Settle in and discover your next story.'}</p>
        <div className="button-row">
          <Link className="button primary" to={`/watch/${video.videoId}`}><Play size={18} fill="currentColor" /> Play</Link>
          <Link className="button secondary" to={`/video/${video.videoId}`}><Info size={18} /> Details</Link>
        </div>
      </div>
    </section>
  )
}
