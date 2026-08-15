import { useEffect, useState } from 'react'
import EmptyState from '../../components/EmptyState'
import Loading from '../../components/Loading'
import StatusBadge from '../../components/StatusBadge'
import { getAdminSubscriptions } from '../../services/admin'
import { showErrorToast } from '../../services/api'

export default function AdminSubscriptions() {
  const [items, setItems] = useState([]); const [loading, setLoading] = useState(true)
  useEffect(() => { getAdminSubscriptions().then(setItems).catch(showErrorToast).finally(() => setLoading(false)) }, [])
  return <div><div className="admin-heading"><div><p className="eyebrow">Membership records</p><h1>Subscriptions</h1></div></div>{loading ? <Loading /> : items.length ? <div className="data-table-wrap"><table className="data-table"><thead><tr><th>ID</th><th>User</th><th>Plan</th><th>Start</th><th>End</th><th>Auto renew</th><th>Status</th></tr></thead><tbody>{items.map((item) => <tr key={item.subscriptionId}><td>#{item.subscriptionId}</td><td>#{item.userId}</td><td>#{item.planId}</td><td>{item.startDate}</td><td>{item.endDate}</td><td>{item.autoRenew ? 'Yes' : 'No'}</td><td><StatusBadge value={item.subscriptionStatus} /></td></tr>)}</tbody></table></div> : <EmptyState title="No subscriptions found" />}</div>
}
