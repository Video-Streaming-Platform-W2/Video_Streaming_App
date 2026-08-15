import { BookmarkPlus, Info, Play } from 'lucide-react'
import { Link } from 'react-router-dom'
import PosterImage from './PosterImage'

export default function VideoCard({ video, onWatchlist, reason }) {
  return (
    <article className="video-card">
      <Link to={`/video/${video.videoId}`} className="poster-link" aria-label={`View ${video.title}`}>
        <PosterImage source={video.thumbnailName} alt={video.title} className="video-poster" />
        <span className="type-label">{video.contentType?.replaceAll('_', ' ')}</span>
        <span className={`access-badge poster-access ${(video.accessLevel || 'FREE').toLowerCase()}`}>{video.accessLevel || 'FREE'}</span>
      </Link>
      <div className="video-card-body">
        <h3>{video.title}</h3>
        <p className="video-meta">{[video.releaseYear, video.language, video.ageRating].filter(Boolean).join(' • ')}</p>
        {reason && <p className="recommendation-reason">{reason}</p>}
        <div className="card-actions">
          <Link className="icon-button primary" to={`/watch/${video.videoId}`} title="Play"><Play size={17} fill="currentColor" /></Link>
          <Link className="icon-button" to={`/video/${video.videoId}`} title="Details"><Info size={17} /></Link>
          {onWatchlist && <button className="icon-button" onClick={() => onWatchlist(video.videoId)} title="Add to watchlist"><BookmarkPlus size={17} /></button>}
        </div>
      </div>
    </article>
  )
}
