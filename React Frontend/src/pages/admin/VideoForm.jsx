import { ArrowLeft, ImagePlus, Save, Upload, X } from 'lucide-react'
import { useEffect, useMemo, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { toast } from 'react-toastify'
import PosterImage from '../../components/PosterImage'
import { createVideo, getAdminCategories, getAdminVideo, getAdminVideoCategories, updateVideo, uploadFile, uploadImage } from '../../services/admin'
import { showErrorToast } from '../../services/api'
import { enums } from '../../services/config'

const emptyVideo = { title: '', description: '', contentType: 'MOVIE', releaseYear: '', durationMinutes: '', language: '', ageRating: 'ALL', accessLevel: 'FREE', thumbnailName: '', bannerName: '', videoUrl: '', trailerUrl: '', status: 'PUBLISHED', categoryIds: [] }
const imageTypes = ['image/jpeg', 'image/png', 'image/webp']

function isHttpUrl(value) {
  if (!value.trim()) return true
  try {
    const url = new URL(value)
    return url.protocol === 'http:' || url.protocol === 'https:'
  } catch { return false }
}

export default function VideoForm({ editing = false }) {
  const { videoId } = useParams()
  const [form, setForm] = useState(emptyVideo)
  const [categories, setCategories] = useState([])
  const [files, setFiles] = useState({ video: null, thumbnail: null, banner: null })
  const [saving, setSaving] = useState(false)
  const [uploadProgress, setUploadProgress] = useState(0)
  const navigate = useNavigate()
  const thumbnailPreview = useMemo(() => files.thumbnail ? URL.createObjectURL(files.thumbnail) : '', [files.thumbnail])
  const bannerPreview = useMemo(() => files.banner ? URL.createObjectURL(files.banner) : '', [files.banner])

  useEffect(() => () => { if (thumbnailPreview) URL.revokeObjectURL(thumbnailPreview); if (bannerPreview) URL.revokeObjectURL(bannerPreview) }, [thumbnailPreview, bannerPreview])
  useEffect(() => { async function load() { try { setCategories(await getAdminCategories()); if (editing) { const [video, links] = await Promise.all([getAdminVideo(videoId), getAdminVideoCategories(videoId)]); setForm({ ...emptyVideo, ...video, releaseYear: video.releaseYear || '', durationMinutes: video.durationMinutes || '', thumbnailName: video.thumbnailName || '', bannerName: video.bannerName || '', categoryIds: links.map((item) => item.categoryId) }) } } catch (error) { showErrorToast(error) } } load() }, [editing, videoId])

  function setField(field, value) { setForm((current) => ({ ...current, [field]: value })) }
  function toggleCategory(categoryId) { setForm((current) => ({ ...current, categoryIds: current.categoryIds.includes(categoryId) ? current.categoryIds.filter((id) => id !== categoryId) : [...current.categoryIds, categoryId] })) }
  function selectImage(kind, file) { if (!file) return; if (!imageTypes.includes(file.type)) return toast.error('Only JPG, PNG and WEBP images are allowed'); if (file.size > 10 * 1024 * 1024) return toast.error('Image must be 10 MB or smaller'); setFiles((current) => ({ ...current, [kind]: file })) }

  async function onSubmit(event) {
    event.preventDefault()
    if (!form.title.trim() || (!form.videoUrl.trim() && !files.video)) return toast.error('Title and a video file or URL are required')
    if (!isHttpUrl(form.trailerUrl)) return toast.error('Trailer URL must begin with http:// or https://')
    setSaving(true); setUploadProgress(0)
    try {
      let videoUrl = form.videoUrl; let thumbnailName = form.thumbnailName; let bannerName = form.bannerName
      if (files.video) videoUrl = (await uploadFile(files.video, (progress) => setUploadProgress(progress.total ? Math.round(progress.loaded / progress.total * 100) : 0))).url
      if (files.thumbnail) thumbnailName = (await uploadImage('thumbnail', files.thumbnail)).url
      if (files.banner) bannerName = (await uploadImage('banner', files.banner)).url
      const body = { ...form, videoUrl, thumbnailName, bannerName, releaseYear: form.releaseYear ? Number(form.releaseYear) : null, durationMinutes: form.durationMinutes ? Number(form.durationMinutes) : null }
      if (editing) await updateVideo(videoId, body); else await createVideo(body)
      toast.success(editing ? 'Video updated' : 'Video created'); navigate('/admin/videos')
    } catch (error) { showErrorToast(error) } finally { setSaving(false); setUploadProgress(0) }
  }

  const imageControl = (kind, label, current, preview, ratioClass) => <div className="media-image-field"><div className={`media-preview ${ratioClass}`}>{preview ? <img src={preview} alt={`New ${label}`} /> : <PosterImage source={current} alt={`Current ${label}`} />}</div><div><strong>{preview ? `New ${label}` : `Current ${label}`}</strong><small>{files[kind]?.name || (current ? 'Existing image will be kept unless replaced.' : `No ${label} selected.`)}</small><label className="file-upload small"><ImagePlus size={18}/><span>{current ? `Replace ${label}` : `Choose ${label}`}<small>JPG, PNG or WEBP · maximum 10 MB</small></span><input type="file" accept="image/jpeg,image/png,image/webp" onChange={(event) => selectImage(kind, event.target.files[0])} disabled={saving}/></label>{files[kind]&&<button type="button" className="text-button" onClick={()=>setFiles((value)=>({...value,[kind]:null}))}><X size={15}/> Remove selection</button>}</div></div>

  return <form className="admin-form" onSubmit={onSubmit}><Link className="back-link" to="/admin/videos"><ArrowLeft size={16} /> Videos</Link><div className="admin-heading"><div><p className="eyebrow">Content metadata</p><h1>{editing ? 'Edit video' : 'Add video'}</h1></div></div><div className="form-section"><h2>Basic information</h2><div className="form-grid two"><label>Title<input required value={form.title} onChange={(e) => setField('title', e.target.value)} /></label><label>Content type<select value={form.contentType} onChange={(e) => setField('contentType', e.target.value)}>{enums.contentTypes.map((value) => <option key={value}>{value}</option>)}</select></label></div><label>Description<textarea rows="4" value={form.description} onChange={(e) => setField('description', e.target.value)} /></label><div className="form-grid four"><label>Release year<input type="number" value={form.releaseYear} onChange={(e) => setField('releaseYear', e.target.value)} /></label><label>Duration (minutes)<input type="number" value={form.durationMinutes} onChange={(e) => setField('durationMinutes', e.target.value)} /></label><label>Language<input value={form.language} onChange={(e) => setField('language', e.target.value)} /></label><label>Age rating<select value={form.ageRating} onChange={(e) => setField('ageRating', e.target.value)}>{enums.ageRatings.map((value) => <option key={value}>{value}</option>)}</select></label></div><label>Video access level<select value={form.accessLevel} onChange={(e) => setField('accessLevel', e.target.value)}>{enums.videoAccessLevels.map((value) => <option key={value} value={value}>{value[0] + value.slice(1).toLowerCase()}</option>)}</select></label></div><div className="form-section"><h2>Media</h2><label className="file-upload"><Upload size={21} /><span>{files.video ? files.video.name : editing ? 'Replace video file (optional)' : 'Choose a video file'}<small>{saving&&files.video?`Uploading ${uploadProgress}%`:'Maximum backend request size: 500 MB'}</small></span><input type="file" accept="video/*" onChange={(event)=>setFiles((value)=>({...value,video:event.target.files[0]||null}))} disabled={saving}/></label><label>Protected video URL<input value={form.videoUrl} onChange={(e) => setField('videoUrl', e.target.value)} placeholder="Kept during edit unless a replacement is uploaded" /></label><div className="media-image-grid">{imageControl('thumbnail','thumbnail',form.thumbnailName,thumbnailPreview,'poster-ratio')}{imageControl('banner','banner',form.bannerName,bannerPreview,'banner-ratio')}</div><label>Trailer URL<input type="url" value={form.trailerUrl} onChange={(e) => setField('trailerUrl', e.target.value)} placeholder="https://www.youtube.com/watch?v=..." /></label></div><div className="form-section"><h2>Publishing</h2><label>Status<select value={form.status} onChange={(e) => setField('status', e.target.value)}>{enums.contentStatuses.map((value) => <option key={value}>{value}</option>)}</select></label><div className="category-checks">{categories.map((category) => <label key={category.categoryId}><input type="checkbox" checked={form.categoryIds.includes(category.categoryId)} onChange={() => toggleCategory(category.categoryId)} />{category.categoryName}</label>)}</div></div><button className="button primary" disabled={saving}><Save size={17} /> {saving ? (files.video||files.thumbnail||files.banner?'Uploading and saving...':'Updating...') : editing?'Update video':'Save video'}</button></form>
}
