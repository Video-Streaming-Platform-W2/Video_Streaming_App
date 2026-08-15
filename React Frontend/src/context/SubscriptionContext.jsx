import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react'
import { useAuth } from './AuthContext'
import { getPlans } from '../services/content'
import { getMySubscriptions } from '../services/subscriptions'

const SubscriptionContext = createContext(null)

export function SubscriptionProvider({ children }) {
  const { isAuthenticated, role } = useAuth()
  const [subscriptions, setSubscriptions] = useState([])
  const [plans, setPlans] = useState([])
  const [loading, setLoading] = useState(false)

  const refreshSubscriptions = useCallback(async () => {
    if (!isAuthenticated || role !== 'USER') {
      setSubscriptions([])
      setPlans([])
      return []
    }
    setLoading(true)
    try {
      const [nextSubscriptions, nextPlans] = await Promise.all([getMySubscriptions(), getPlans()])
      setSubscriptions(nextSubscriptions)
      setPlans(nextPlans)
      return nextSubscriptions
    } finally {
      setLoading(false)
    }
  }, [isAuthenticated, role])

  useEffect(() => {
    refreshSubscriptions().catch(() => {
      // Individual pages surface request errors; navbar status remains unobtrusive.
    })
  }, [refreshSubscriptions])

  const activeSubscription = useMemo(() => subscriptions
    .filter((item) => item.subscriptionStatus === 'ACTIVE')
    .sort((a, b) => String(b.endDate).localeCompare(String(a.endDate)))[0] || null, [subscriptions])
  const activePlan = useMemo(() => plans.find((plan) => plan.planId === activeSubscription?.planId) || null,
    [activeSubscription, plans])

  const value = useMemo(() => ({ subscriptions, activeSubscription, activePlan, loading, refreshSubscriptions }),
    [subscriptions, activeSubscription, activePlan, loading, refreshSubscriptions])

  return <SubscriptionContext.Provider value={value}>{children}</SubscriptionContext.Provider>
}

export const useSubscription = () => useContext(SubscriptionContext)
