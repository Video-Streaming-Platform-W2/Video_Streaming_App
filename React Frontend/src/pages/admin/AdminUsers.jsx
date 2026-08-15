import { useEffect, useState } from 'react'
import { toast } from 'react-toastify'
import EmptyState from '../../components/EmptyState'
import Loading from '../../components/Loading'
import StatusBadge from '../../components/StatusBadge'
import { getAdminUsers, updateUserStatus } from '../../services/admin'
import { showErrorToast } from '../../services/api'
import { enums } from '../../services/config'

export default function AdminUsers() {
  const [items, setItems] = useState([])
  const [loading, setLoading] = useState(true)
  async function load() { setLoading(true); try { setItems(await getAdminUsers()) } catch (error) { showErrorToast(error) } finally { setLoading(false) } }
  useEffect(() => { load() }, [])
  async function change(userId, status) { try { await updateUserStatus(userId, status); toast.success('User status updated'); await load() } catch (error) { showErrorToast(error) } }
  return <div><div className="admin-heading"><div><p className="eyebrow">Access control</p><h1>Users</h1><p>Administrator accounts cannot be changed through this endpoint.</p></div></div>{loading ? <Loading /> : items.length ? <div className="data-table-wrap"><table className="data-table"><thead><tr><th>User</th><th>Email</th><th>Mobile</th><th>Role</th><th>Verified</th><th>Status</th></tr></thead><tbody>{items.map((item) => <tr key={item.userId}><td><strong>{item.fullName}</strong><small>#{item.userId}</small></td><td>{item.email}</td><td>{item.mobile}</td><td>{item.role}</td><td><StatusBadge value={item.verifiedStatus} /></td><td>{item.role === 'ADMIN' ? <StatusBadge value={item.status} /> : <select className="table-select" value={item.status} onChange={(e) => change(item.userId, e.target.value)}>{enums.userStatuses.map((status) => <option key={status}>{status}</option>)}</select>}</td></tr>)}</tbody></table></div> : <EmptyState title="No users found" />}</div>
}
