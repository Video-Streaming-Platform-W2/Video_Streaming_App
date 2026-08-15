import { Check, ChevronLeft, CreditCard, Monitor, ShieldCheck, Sparkles } from 'lucide-react'
import { useEffect, useMemo, useRef, useState } from 'react'
import { Link, useLocation, useNavigate, useParams } from 'react-router-dom'
import { toast } from 'react-toastify'
import EmptyState from '../components/EmptyState'
import { useSubscription } from '../context/SubscriptionContext'
import { getErrorMessage } from '../services/api'
import { getPlans } from '../services/content'
import { createRazorpayOrder, verifyRazorpayPayment } from '../services/subscriptions'

let razorpayScriptPromise

function loadRazorpayCheckout() {
  if (window.Razorpay) return Promise.resolve()
  if (razorpayScriptPromise) return razorpayScriptPromise
  razorpayScriptPromise = new Promise((resolve, reject) => {
    const existing = document.querySelector('script[src="https://checkout.razorpay.com/v1/checkout.js"]')
    const script = existing || document.createElement('script')
    script.addEventListener('load', () => window.Razorpay ? resolve() : reject(new Error('Razorpay Checkout could not be initialized')), { once: true })
    script.addEventListener('error', () => reject(new Error('Unable to load Razorpay Checkout. Check your connection and try again.')), { once: true })
    if (!existing) {
      script.src = 'https://checkout.razorpay.com/v1/checkout.js'
      script.async = true
      document.body.appendChild(script)
    }
  }).catch((error) => {
    razorpayScriptPromise = undefined
    throw error
  })
  return razorpayScriptPromise
}

function billingLabel(days) {
  if (days >= 360) return 'Yearly'
  if (days >= 28 && days <= 31) return 'Monthly'
  return `${days}-day plan`
}

function friendlyPaymentError(error) {
  if (error.code === 'CHECKOUT_CLOSED') return 'Payment cancelled. You have not been charged.'
  if (error.code === 'PAYMENT_FAILED') return error.description || 'Razorpay could not complete the payment. Please try again.'
  if (!error.response) return error.message?.includes('Razorpay') ? error.message : 'Network error. Check your connection and try again.'
  const messages = {
    403: 'You do not have permission to purchase this plan.',
    404: 'This plan or payment order is no longer available.',
    409: 'This payment is already being processed. Please check your subscriptions.',
    422: 'The payment details were rejected. Please try again.',
    500: 'The payment service is temporarily unavailable. Please try again later.',
  }
  return error.response?.data?.message || messages[error.response.status] || getErrorMessage(error)
}

function openCheckout(order) {
  return new Promise((resolve, reject) => {
    let settled = false
    const finish = (callback, value) => {
      if (settled) return
      settled = true
      callback(value)
    }
    const checkout = new window.Razorpay({
      key: order.keyId,
      amount: order.amount,
      currency: order.currency,
      name: 'FrameHouse',
      description: order.description || `${order.planName} subscription`,
      order_id: order.razorpayOrderId,
      prefill: { name: order.prefillName || '', email: order.prefillEmail || '', contact: order.prefillContact || '' },
      theme: { color: '#7c3aed' },
      handler: (response) => finish(resolve, response),
      modal: { ondismiss: () => finish(reject, Object.assign(new Error('Checkout closed'), { code: 'CHECKOUT_CLOSED' })) },
    })
    checkout.on('payment.failed', (response) => finish(reject, Object.assign(
      new Error(response.error?.description || 'Payment failed'),
      { code: 'PAYMENT_FAILED', description: response.error?.description },
    )))
    checkout.open()
  })
}

export default function PlanDetails() {
  const { planId } = useParams()
  const location = useLocation()
  const navigate = useNavigate()
  const { refreshSubscriptions } = useSubscription()
  const [plan, setPlan] = useState(location.state?.plan || null)
  const [loading, setLoading] = useState(!location.state?.plan)
  const [paymentState, setPaymentState] = useState('idle')
  const [localPaymentId, setLocalPaymentId] = useState(null)
  const [verifiedSubscription, setVerifiedSubscription] = useState(null)
  const requestInFlight = useRef(false)

  useEffect(() => {
    if (plan && String(plan.planId) === planId) return
    setLoading(true)
    getPlans()
      .then((items) => setPlan(items.find((item) => String(item.planId) === planId) || null))
      .catch((error) => toast.error(getErrorMessage(error)))
      .finally(() => setLoading(false))
  }, [plan, planId])

  const features = useMemo(() => plan ? [
    `${plan.maxScreens} simultaneous screen${plan.maxScreens === 1 ? '' : 's'}`,
    `${plan.videoQuality.replaceAll('_', ' ')} video quality`,
    ...(plan.allowedVideoLevels || []).map((level) => `${level[0] + level.slice(1).toLowerCase()} video access`),
    'Watch on TV, mobile, tablet and laptop',
  ] : [], [plan])

  async function pay() {
    if (!plan || requestInFlight.current) return
    requestInFlight.current = true
    setPaymentState('loading-checkout')
    try {
      await loadRazorpayCheckout()
      setPaymentState('creating-order')
      const order = await createRazorpayOrder({ planId: plan.planId, autoRenew: true })
      setLocalPaymentId(order.localPaymentId)
      setPaymentState('awaiting-payment')
      const checkoutResponse = await openCheckout(order)
      setPaymentState('verifying')
      const verification = await verifyRazorpayPayment({
        localPaymentId: order.localPaymentId,
        razorpayOrderId: checkoutResponse.razorpay_order_id,
        razorpayPaymentId: checkoutResponse.razorpay_payment_id,
        razorpaySignature: checkoutResponse.razorpay_signature,
      })
      setVerifiedSubscription(verification.subscription)
      setPaymentState('success')
      toast.success('Payment verified. Your subscription is active.')
      refreshSubscriptions().catch(() => toast.warning('Subscription activated. Refresh the page if the plan badge does not update.'))
    } catch (error) {
      setPaymentState('idle')
      if (error.code === 'CHECKOUT_CLOSED') toast.info(friendlyPaymentError(error))
      else toast.error(friendlyPaymentError(error))
    } finally {
      requestInFlight.current = false
    }
  }

  if (loading) return <div className="page-content narrow"><div className="plan-details-skeleton" aria-label="Loading plan details"><span /><span /><span /><span /></div></div>
  if (!plan) return <div className="page-content narrow"><EmptyState title="Plan not found" message="This subscription plan may no longer be available." /></div>
  if (paymentState === 'success') return <div className="page-content narrow"><section className="payment-success" aria-live="polite"><div className="success-check"><Check /></div><p className="eyebrow">Subscription activated</p><h1>Payment Successful</h1><p>Your {plan.planName} plan is ready. Start watching right away.</p><div className="success-summary"><span>Plan name<strong>{plan.planName}</strong></span><span>Start date<strong>{verifiedSubscription?.startDate || 'Active now'}</strong></span><span>Expiry date<strong>{verifiedSubscription?.endDate || '—'}</strong></span></div><div className="button-row success-actions"><button className="button secondary" onClick={() => navigate('/home')}>Go to Home</button><button className="button primary" onClick={() => navigate('/browse')}>Watch Now</button></div></section></div>

  const busy = paymentState !== 'idle'
  const buttonText = {
    'loading-checkout': 'Loading secure checkout…',
    'creating-order': 'Creating payment order…',
    'awaiting-payment': 'Complete payment in Razorpay…',
    verifying: 'Verifying payment…',
  }[paymentState] || 'Pay with Razorpay'

  return <div className="page-content plan-details-page">
    <Link className="back-link" to="/subscriptions"><ChevronLeft size={17} /> All plans</Link>
    <section className="plan-details-card">
      <div className="plan-details-copy">
        <div className="plan-details-badges"><span className="billing-badge">{billingLabel(plan.durationDays)}</span><span className="secure-badge"><ShieldCheck size={14} /> Secure checkout</span></div>
        <p className="eyebrow">Your selected plan</p>
        <h1>{plan.planName}</h1>
        <p className="plan-description">{plan.description || 'A flexible streaming plan for your favourite entertainment.'}</p>
        <div className="detail-price"><span>₹</span><strong>{Number(plan.price).toLocaleString('en-IN')}</strong><small> / {billingLabel(plan.durationDays).replace('ly', '').toLowerCase()}</small></div>
        <dl className="plan-facts">
          <div><dt>Duration</dt><dd>{plan.durationDays} days</dd></div>
          <div><dt>Screens</dt><dd>{plan.maxScreens}</dd></div>
          <div><dt>Video quality</dt><dd>{plan.videoQuality.replaceAll('_', ' ')}</dd></div>
          <div><dt>Auto renewal</dt><dd>Enabled</dd></div>
        </dl>
      </div>
      <div className="plan-features-panel">
        <div className="feature-heading"><span><Sparkles size={20} /></span><div><p className="eyebrow">Everything included</p><h2>Plan features</h2></div></div>
        <ul>{features.map((feature) => <li key={feature}><span><Check size={15} /></span>{feature}</li>)}</ul>
        <div className="payment-assurance"><Monitor size={18} /><span>Stream across your favourite devices</span></div>
        <button className="button primary razorpay-button" type="button" onClick={pay} disabled={busy} aria-busy={busy}><CreditCard size={19} /> {buttonText}</button>
        <p className="checkout-note">Your subscription activates only after secure server verification.</p>
        {localPaymentId && busy && <span className="payment-reference">Payment reference #{localPaymentId}</span>}
      </div>
    </section>
  </div>
}
