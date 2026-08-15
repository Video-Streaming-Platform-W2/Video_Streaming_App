import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react'
import { getProfiles } from '../services/user'
import { clearSelectedProfile, readAuth, readSelectedProfile, saveSelectedProfile } from '../utils/authStorage'
import { useAuth } from './AuthContext'

const ProfileContext = createContext(null)

export function ProfileProvider({ children }) {
  const { user } = useAuth()
  const [profiles, setProfiles] = useState([])
  const [selectedProfile, setSelectedProfileState] = useState(readSelectedProfile)
  const [profilesLoading, setProfilesLoading] = useState(false)
  const [profileInitialized, setProfileInitialized] = useState(false)

  const refreshProfiles = useCallback(async () => {
    const auth = readAuth()
    if (!auth?.token || auth.role !== 'USER') {
      setProfiles([])
      setSelectedProfileState(null)
      clearSelectedProfile()
      setProfileInitialized(true)
      return []
    }
    setProfilesLoading(true)
    try {
      const items = await getProfiles()
      const availableProfiles = items || []
      const storedProfile = readSelectedProfile()
      const current = storedProfile
        ? availableProfiles.find((profile) => profile.profileId === storedProfile.profileId)
        : null
      const nextProfile = current
        || availableProfiles.find((profile) => profile.defaultProfile === true)
        || null
      setProfiles(availableProfiles)
      setSelectedProfileState(nextProfile)
      if (nextProfile) saveSelectedProfile(nextProfile)
      else clearSelectedProfile()
      return availableProfiles
    } catch (error) {
      setProfiles([])
      setSelectedProfileState(null)
      clearSelectedProfile()
      throw error
    } finally {
      setProfilesLoading(false)
      setProfileInitialized(true)
    }
  }, [])

  useEffect(() => {
    setProfileInitialized(false)
    refreshProfiles().catch(() => undefined)
  }, [user?.token, user?.role, refreshProfiles])

  function selectProfile(profile) {
    saveSelectedProfile(profile)
    setSelectedProfileState(profile)
    setProfileInitialized(true)
  }

  function clearProfile() {
    clearSelectedProfile()
    setSelectedProfileState(null)
  }

  const value = useMemo(() => ({
    profiles,
    selectedProfile,
    profilesLoading,
    profileInitialized,
    selectProfile,
    clearProfile,
    refreshProfiles,
  }), [profiles, selectedProfile, profilesLoading, profileInitialized, refreshProfiles])

  return <ProfileContext.Provider value={value}>{children}</ProfileContext.Provider>
}

export const useProfile = () => useContext(ProfileContext)
