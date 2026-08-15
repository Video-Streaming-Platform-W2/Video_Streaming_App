import { Check, Pencil, Plus, Trash2 } from 'lucide-react'
import { Link, useNavigate } from 'react-router-dom'
import { toast } from 'react-toastify'
import EmptyState from '../components/EmptyState'
import Loading from '../components/Loading'
import { useProfile } from '../context/ProfileContext'
import { deleteProfile } from '../services/user'
import { getErrorMessage } from '../services/api'
import ProfileAvatar from '../components/ProfileAvatar'

export default function Profiles() {
  const { profiles, selectedProfile, profilesLoading, selectProfile, refreshProfiles } = useProfile()
  const navigate = useNavigate()

  function choose(profile) {
    selectProfile(profile)
    navigate('/home')
  }

  async function remove(event, profile) {
    event.stopPropagation()
    if (!window.confirm(`Delete profile “${profile.displayName}”?`)) return
    try {
      await deleteProfile(profile.profileId)
      toast.success('Profile deleted')
      await refreshProfiles()
    } catch (error) { toast.error(getErrorMessage(error)) }
  }

  if (profilesLoading) return <Loading label="Loading profiles" />
  return (
    <main className="profiles-page">
      <div className="profiles-heading"><p className="eyebrow">Who is watching?</p><h1>Choose a profile</h1><p>History, watchlists and activity stay with the selected profile.</p></div>
      {profiles.length ? <div className="profile-grid">
        {profiles.map((profile, index) => (
          <article key={profile.profileId} className={selectedProfile?.profileId === profile.profileId ? 'profile-card selected' : 'profile-card'} onClick={() => choose(profile)}>
            <ProfileAvatar profile={profile} fallbackClass={`avatar-${index % 5}`} />
            <h2>{profile.displayName}</h2><p>{profile.ageRatingPreference} • {profile.languagePreference || 'Any language'}</p>
            {selectedProfile?.profileId === profile.profileId && <span className="selected-check"><Check size={14} /></span>}
            <div className="profile-actions"><Link to={`/profiles/${profile.profileId}/edit`} onClick={(e) => e.stopPropagation()} title="Edit profile"><Pencil size={16} /></Link><button onClick={(e) => remove(e, profile)} title="Delete profile"><Trash2 size={16} /></button></div>
          </article>
        ))}
        {profiles.length < 5 && <Link to="/profiles/new" className="profile-card add-profile"><div className="avatar add"><Plus size={36} /></div><h2>Add profile</h2><p>Up to five profiles</p></Link>}
      </div> : <EmptyState title="Create your first profile" message="A profile is required for watchlists, likes and viewing history." action={<Link className="button primary" to="/profiles/new"><Plus size={17} /> Create profile</Link>} />}
    </main>
  )
}
