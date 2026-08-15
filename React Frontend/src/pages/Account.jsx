import { Baby, Mail, Phone, ShieldCheck, UserRound } from 'lucide-react'
import { useEffect, useState } from 'react'
import Loading from '../components/Loading'
import { useAuth } from '../context/AuthContext'
import { useProfile } from '../context/ProfileContext'
import { showErrorToast } from '../services/api'
import { getCurrentUser } from '../services/user'

export default function Account() {
  const { user } = useAuth()
  const { selectedProfile } = useProfile()
  const [account, setAccount] = useState(user)
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    let active = true
    getCurrentUser()
      .then((data) => { if (active) setAccount(data) })
      .catch((error) => { if (active) showErrorToast(error) })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [])

  if (loading) return <Loading label="Loading account details" />
  return <div className="page-content narrow"><div className="page-heading"><div><p className="eyebrow">Account</p><h1>{account?.fullName || user.fullName}</h1></div></div><section className="account-summary"><div className="account-avatar"><UserRound size={34} /></div><div><span>Full name</span><p><UserRound size={16} /> {account?.fullName || user.fullName}</p></div><div><span>Profile name</span><p><UserRound size={16} /> {selectedProfile?.displayName || 'Not provided'}</p></div><div><span>Email</span><p><Mail size={16} /> {account?.email || user.email}</p></div><div><span>Mobile number</span><p><Phone size={16} /> {account?.mobile || 'Not provided'}</p></div><div><span>Age restriction</span><p><Baby size={16} /> {selectedProfile?.ageRatingPreference || 'Not provided'}</p></div><div><span>Role</span><p><ShieldCheck size={16} /> {account?.role || user.role}</p></div></section></div>
}
