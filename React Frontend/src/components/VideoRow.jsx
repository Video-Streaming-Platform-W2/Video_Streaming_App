import EmptyState from './EmptyState'
import VideoCard from './VideoCard'
import { ArrowRight } from 'lucide-react'
import { Link } from 'react-router-dom'

export default function VideoRow({ title, videos = [], onWatchlist, linkTo }) {
  return (
    <section className="content-section">
      <div className="section-heading">
        <h2>{linkTo ? <Link className="section-title-link" to={linkTo}>{title}<ArrowRight size={18} /></Link> : title}</h2>
        {linkTo ? <Link className="section-view-link" to={linkTo}>View all</Link> : <span>{videos.length} titles</span>}
      </div>
      {videos.length ? (
        <div className="video-row">
          {videos.map((video) => <VideoCard key={video.videoId} video={video} onWatchlist={onWatchlist} reason={video.reason} />)}
        </div>
      ) : <EmptyState title="No titles found" />}
    </section>
  )
}
