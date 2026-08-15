import { useEffect, useState } from 'react'
import { toast } from 'react-toastify'
import EmptyState from '../components/EmptyState'
import Loading from '../components/Loading'
import StatusBadge from '../components/StatusBadge'
import { getErrorMessage } from '../services/api'
import { getPayments } from '../services/subscriptions'

export default function Payments() {
  const [items, setItems] = useState([])
  const [loading, setLoading] = useState(true)
  useEffect(() => { getPayments().then(setItems).catch((error) => toast.error(getErrorMessage(error))).finally(() => setLoading(false)) }, [])
  return <div className="page-content"><div className="page-heading"><div><p className="eyebrow">Billing records</p><h1>Payment history</h1></div></div>{loading ? <Loading /> : items.length ? <div className="data-table-wrap"><table className="data-table"><thead><tr><th>Transaction</th><th>Subscription</th><th>Amount</th><th>Method</th><th>Date</th><th>Status</th></tr></thead><tbody>{items.map((item) => <tr key={item.paymentId}><td>{item.transactionId}</td><td>#{item.subscriptionId}</td><td>₹{Number(item.amount).toLocaleString('en-IN')}</td><td>{item.paymentMethod?.replaceAll('_', ' ')}</td><td>{item.paymentDate ? new Date(item.paymentDate).toLocaleString() : ''}</td><td><StatusBadge value={item.paymentStatus} /></td></tr>)}</tbody></table></div> : <EmptyState title="No payments found" />}</div>
}
