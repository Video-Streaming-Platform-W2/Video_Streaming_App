import { UserRound } from 'lucide-react'
import { useEffect, useState } from 'react'
import { getProfilePhoto } from '../services/user'

export default function ProfileAvatar({ profile, className = '', fallbackClass = '' }) {
  const [photoUrl, setPhotoUrl] = useState('')

  useEffect(() => {
    let active = true
    let objectUrl = ''

    async function loadPhoto() {
      if (!profile?.profileId || !profile?.avatarName) {
        setPhotoUrl('')
        return
      }
      try {
        const photo = await getProfilePhoto(profile.profileId)
        objectUrl = URL.createObjectURL(photo)
        if (active) setPhotoUrl(objectUrl)
      } catch {
        if (active) setPhotoUrl('')
      }
    }

    loadPhoto()
    return () => {
      active = false
      if (objectUrl) URL.revokeObjectURL(objectUrl)
    }
  }, [profile?.profileId, profile?.avatarName])

  const initials = profile?.displayName?.trim().slice(0, 2).toUpperCase()

  return (
    <div className={`avatar ${fallbackClass} ${className}`.trim()}>
      {photoUrl
        ? <img className="profile-photo" src={photoUrl} alt={`${profile.displayName} profile`} />
        : initials ? <span>{initials}</span> : <UserRound size={36} />}
    </div>
  )
}
