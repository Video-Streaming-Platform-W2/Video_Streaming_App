import { Search } from 'lucide-react'
import { useEffect, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { toast } from 'react-toastify'
import EmptyState from '../components/EmptyState'
import Loading from '../components/Loading'
import { useProfile } from '../context/ProfileContext'
import { getSearchHistory } from '../services/activity'
import { getErrorMessage } from '../services/api'

export default function SearchHistory() {
  const { selectedProfile } = useProfile()
  const [items, setItems] = useState([])
  const [loading, setLoading] = useState(true)
  const navigate = useNavigate()
  useEffect(() => { async function load() { if (!selectedProfile) { setLoading(false); return } try { setItems(await getSearchHistory(selectedProfile.profileId)) } catch (error) { toast.error(getErrorMessage(error)) } finally { setLoading(false) } } load() }, [selectedProfile])
  if (!selectedProfile) return <div className="page-content"><EmptyState title="Choose a profile" action={<Link className="button primary" to="/profiles">Choose profile</Link>} /></div>
  return <div className="page-content narrow"><div className="page-heading"><div><p className="eyebrow">Recent discovery</p><h1>Search history</h1></div></div>{loading ? <Loading /> : items.length ? <div className="simple-list">{items.map((item) => <button key={item.searchId} onClick={() => navigate(`/search?q=${encodeURIComponent(item.searchText)}`)}><Search size={17} /><span>{item.searchText}</span><time>{item.searchedAt ? new Date(item.searchedAt).toLocaleString() : ''}</time></button>)}</div> : <EmptyState title="No searches yet" />}</div>
}
