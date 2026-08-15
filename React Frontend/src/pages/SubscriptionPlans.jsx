import { Check, MonitorPlay } from 'lucide-react'
import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { toast } from 'react-toastify'
import EmptyState from '../components/EmptyState'
import Loading from '../components/Loading'
import { getErrorMessage } from '../services/api'
import { getPlans } from '../services/content'

export default function SubscriptionPlans() {
  const [plans, setPlans] = useState([])
  const [loading, setLoading] = useState(true)
  const navigate = useNavigate()

  useEffect(() => {
    getPlans().then(setPlans).catch((error) => toast.error(getErrorMessage(error))).finally(() => setLoading(false))
  }, [])

  return <div className="page-content">
    <div className="page-heading"><div><p className="eyebrow">Watch without limits</p><h1>Subscription plans</h1><p>Choose from the active plans configured.</p></div></div>
    {loading ? <Loading /> : plans.length ? <div className="plan-grid">{plans.map((plan) => <article className="plan-card" key={plan.planId}>
      <div className="plan-icon"><MonitorPlay /></div>
      <p className="eyebrow">{plan.videoQuality}</p>
      <h2>{plan.planName}</h2>
      <p>{plan.description}</p>
      <div className="plan-price"><span>₹</span>{Number(plan.price).toLocaleString('en-IN')}<small> / {plan.durationDays} days</small></div>
      <ul>
        <li><Check size={16} /> Up to {plan.maxScreens} active screen{plan.maxScreens > 1 ? 's' : ''}</li>
        <li><Check size={16} /> {plan.videoQuality.replaceAll('_', ' ')} quality</li>
        {(plan.allowedVideoLevels || []).map((level) => <li key={level}><Check size={16} /> {level[0] + level.slice(1).toLowerCase()} videos</li>)}
      </ul>
      <button className="button primary wide" onClick={() => navigate(`/subscriptions/${plan.planId}`, { state: { plan } })}>Choose plan</button>
    </article>)}</div> : <EmptyState title="No plans available" />}
  </div>
}
