import { Eye, MonitorPlay, Pencil, Plus, Trash2 } from 'lucide-react'
import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { toast } from 'react-toastify'
import EmptyState from '../../components/EmptyState'
import Loading from '../../components/Loading'
import StatusBadge from '../../components/StatusBadge'
import PosterImage from '../../components/PosterImage'
import { getAdminVideos, removeVideo } from '../../services/admin'
import { showErrorToast } from '../../services/api'

export default function AdminVideos() {
  const [videos, setVideos] = useState([])
  const [loading, setLoading] = useState(true)

  async function load() {
    setLoading(true)
    try { setVideos(await getAdminVideos()) }
    catch (error) { showErrorToast(error) }
    finally { setLoading(false) }
  }

  useEffect(() => { load() }, [])

  async function remove(video) {
    if (!window.confirm(`Remove “${video.title}”?`)) return
    try {
      await removeVideo(video.videoId)
      toast.success('Video marked as removed')
      await load()
    } catch (error) { showErrorToast(error) }
  }

  return <div>
    <div className="admin-heading">
      <div><p className="eyebrow">Catalogue</p><h1>Videos</h1><p>Create, update and remove movies, series and other content.</p></div>
      <Link className="button primary" to="/admin/videos/add"><Plus size={17} /> Add video</Link>
    </div>
    {loading ? <Loading /> : videos.length ? <div className="data-table-wrap">
      <table className="data-table admin-table"><thead><tr><th>Title</th><th>Type</th><th>Access</th><th>Year</th><th>Language</th><th>Status</th><th>Media</th><th /></tr></thead>
        <tbody>{videos.map((video) => <tr key={video.videoId}>
          <td><div className="admin-video-title"><PosterImage source={video.thumbnailName} alt={video.title}/><span><strong>{video.title}</strong><small>#{video.videoId}</small></span></div></td>
          <td>{video.contentType?.replaceAll('_', ' ')}</td><td><span className={`access-badge ${(video.accessLevel || 'FREE').toLowerCase()}`}>{video.accessLevel || 'FREE'}</span></td><td>{video.releaseYear || '-'}</td><td>{video.language || '-'}</td>
          <td><StatusBadge value={video.status} /></td><td className="url-cell" title={video.videoUrl}>{video.videoUrl}</td>
          <td><div className="table-actions">
            <Link className="icon-button" to={`/admin/videos/${video.videoId}/preview`} title="Preview video"><MonitorPlay size={16} /></Link>
            <Link className="icon-button" to={`/admin/videos/${video.videoId}/reviews`} title="Moderate reviews"><Eye size={16} /></Link>
            <Link className="icon-button" to={`/admin/videos/${video.videoId}/edit`} title="Edit"><Pencil size={16} /></Link>
            <button className="icon-button danger" onClick={() => remove(video)} title="Remove"><Trash2 size={16} /></button>
          </div></td>
        </tr>)}</tbody>
      </table>
    </div> : <EmptyState title="No videos found" />}
  </div>
}
