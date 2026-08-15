import { ArrowLeft, ImagePlus, Save } from 'lucide-react'
import { useEffect, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { toast } from 'react-toastify'
import { useProfile } from '../context/ProfileContext'
import { enums } from '../services/config'
import { createProfile, updateProfile, uploadProfilePhoto } from '../services/user'
import { getErrorMessage } from '../services/api'
import ProfileAvatar from '../components/ProfileAvatar'

const emptyProfile = { displayName: '', avatarName: '', ageRatingPreference: 'ALL', languagePreference: '', defaultProfile: false }

export default function ProfileForm() {
  const { profileId } = useParams()
  const editing = Boolean(profileId)
  const { profiles, selectedProfile, refreshProfiles, selectProfile } = useProfile()
  const [form, setForm] = useState(emptyProfile)
  const [photo, setPhoto] = useState(null)
  const [previewUrl, setPreviewUrl] = useState('')
  const [saving, setSaving] = useState(false)
  const navigate = useNavigate()

  useEffect(() => {
    if (editing) {
      const profile = profiles.find((item) => item.profileId === Number(profileId))
      if (profile) setForm({ displayName: profile.displayName || '', avatarName: profile.avatarName || '', ageRatingPreference: profile.ageRatingPreference || 'ALL', languagePreference: profile.languagePreference || '', defaultProfile: Boolean(profile.defaultProfile) })
    }
  }, [editing, profileId, profiles])

  useEffect(() => {
    if (!photo) {
      setPreviewUrl('')
      return undefined
    }
    const url = URL.createObjectURL(photo)
    setPreviewUrl(url)
    return () => URL.revokeObjectURL(url)
  }, [photo])

  function choosePhoto(event) {
    const file = event.target.files?.[0]
    if (!file) return
    if (!['image/jpeg', 'image/png', 'image/webp'].includes(file.type)) {
      event.target.value = ''
      return toast.error('Choose a JPG, PNG or WEBP image')
    }
    if (file.size > 5 * 1024 * 1024) {
      event.target.value = ''
      return toast.error('Profile photo must be 5 MB or smaller')
    }
    setPhoto(file)
  }

  async function onSubmit(event) {
    event.preventDefault()
    if (!form.displayName.trim()) return toast.error('Display name is required')
    setSaving(true)
    try {
      let saved = editing ? await updateProfile(profileId, form) : await createProfile(form)
      if (photo) saved = await uploadProfilePhoto(saved.profileId, photo)
      await refreshProfiles()
      if (form.defaultProfile || selectedProfile?.profileId === saved.profileId) selectProfile(saved)
      toast.success(editing ? 'Profile updated' : 'Profile created')
      navigate('/profiles')
    } catch (error) { toast.error(getErrorMessage(error)) } finally { setSaving(false) }
  }

  return <main className="form-page"><form className="surface-form" onSubmit={onSubmit}>
    <Link className="back-link" to="/profiles"><ArrowLeft size={16} /> Profiles</Link>
    <div><p className="eyebrow">Viewer settings</p><h1>{editing ? 'Edit profile' : 'Create profile'}</h1></div>
    <div className="profile-photo-editor">
      {previewUrl
        ? <div className="avatar profile-preview"><img className="profile-photo" src={previewUrl} alt="New profile preview" /></div>
        : editing ? <ProfileAvatar profile={profiles.find((item) => item.profileId === Number(profileId))} className="profile-preview" /> : <div className="avatar profile-preview">{form.displayName.trim().slice(0, 2).toUpperCase() || '?'}</div>}
      <label className="file-upload small"><ImagePlus size={22} /><span>{photo ? photo.name : 'Choose profile photo'}<small>JPG, PNG or WEBP, up to 5 MB</small></span><input type="file" accept="image/jpeg,image/png,image/webp" onChange={choosePhoto} /></label>
    </div>
    <label>Display name<input value={form.displayName} onChange={(e) => setForm({ ...form, displayName: e.target.value })} /></label>
    <div className="form-grid two"><label>Age preference<select value={form.ageRatingPreference} onChange={(e) => setForm({ ...form, ageRatingPreference: e.target.value })}>{enums.ageRatings.map((value) => <option key={value}>{value}</option>)}</select></label><label>Language preference<input value={form.languagePreference} onChange={(e) => setForm({ ...form, languagePreference: e.target.value })} placeholder="Hindi, English..." /></label></div>
    <label className="checkbox-row"><input type="checkbox" checked={form.defaultProfile} onChange={(e) => setForm({ ...form, defaultProfile: e.target.checked })} /> Make this the default profile</label>
    <button className="button primary" disabled={saving}><Save size={17} />{saving ? 'Saving...' : 'Save profile'}</button>
  </form></main>
}
