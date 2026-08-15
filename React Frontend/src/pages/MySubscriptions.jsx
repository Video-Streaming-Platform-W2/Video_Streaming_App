import { useEffect, useState } from 'react'
import { toast } from 'react-toastify'
import EmptyState from '../components/EmptyState'
import Loading from '../components/Loading'
import StatusBadge from '../components/StatusBadge'
import { getErrorMessage } from '../services/api'
import { cancelSubscription, getMySubscriptions } from '../services/subscriptions'

export default function MySubscriptions() {
  const [items, setItems] = useState([])
  const [loading, setLoading] = useState(true)
  async function load() { setLoading(true); try { setItems(await getMySubscriptions()) } catch (error) { toast.error(getErrorMessage(error)) } finally { setLoading(false) } }
  useEffect(() => { load() }, [])
  async function cancel(id) { if (!window.confirm('Cancel this subscription?')) return; try { await cancelSubscription(id); toast.success('Subscription cancelled'); await load() } catch (error) { toast.error(getErrorMessage(error)) } }
  return <div className="page-content"><div className="page-heading"><div><p className="eyebrow">Membership</p><h1>My subscriptions</h1></div></div>{loading ? <Loading /> : items.length ? <div className="data-table-wrap"><table className="data-table"><thead><tr><th>ID</th><th>Plan ID</th><th>Start</th><th>End</th><th>Auto renew</th><th>Status</th><th /></tr></thead><tbody>{items.map((item) => <tr key={item.subscriptionId}><td>#{item.subscriptionId}</td><td>{item.planId}</td><td>{item.startDate}</td><td>{item.endDate}</td><td>{item.autoRenew ? 'Yes' : 'No'}</td><td><StatusBadge value={item.subscriptionStatus} /></td><td>{item.subscriptionStatus === 'ACTIVE' && <button className="text-button danger" onClick={() => cancel(item.subscriptionId)}>Cancel</button>}</td></tr>)}</tbody></table></div> : <EmptyState title="No subscriptions found" />}</div>
}
