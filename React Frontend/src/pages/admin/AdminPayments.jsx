import { useEffect, useState } from 'react'
import EmptyState from '../../components/EmptyState'
import Loading from '../../components/Loading'
import StatusBadge from '../../components/StatusBadge'
import { getAdminPayments } from '../../services/admin'
import { showErrorToast } from '../../services/api'

export default function AdminPayments() {
  const [items, setItems] = useState([]); const [loading, setLoading] = useState(true)
  useEffect(() => { getAdminPayments().then(setItems).catch(showErrorToast).finally(() => setLoading(false)) }, [])
  return <div><div className="admin-heading"><div><p className="eyebrow">Revenue records</p><h1>Payments</h1></div></div>{loading ? <Loading /> : items.length ? <div className="data-table-wrap"><table className="data-table"><thead><tr><th>Transaction</th><th>User</th><th>Subscription</th><th>Amount</th><th>Method</th><th>Date</th><th>Status</th></tr></thead><tbody>{items.map((item) => <tr key={item.paymentId}><td>{item.transactionId}</td><td>#{item.userId}</td><td>#{item.subscriptionId}</td><td>₹{Number(item.amount).toLocaleString('en-IN')}</td><td>{item.paymentMethod?.replaceAll('_', ' ')}</td><td>{item.paymentDate ? new Date(item.paymentDate).toLocaleString() : ''}</td><td><StatusBadge value={item.paymentStatus} /></td></tr>)}</tbody></table></div> : <EmptyState title="No payments found" />}</div>
}
