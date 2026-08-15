import api, { responseData } from './api'

export const subscribe = async (body) => responseData(await api.post('/api/user/subscriptions', body))
export const createRazorpayOrder = async (body) => responseData(await api.post('/api/user/payments/razorpay/order', body))
export const verifyRazorpayPayment = async (body) => responseData(await api.post('/api/user/payments/razorpay/verify', body))
export const getMySubscriptions = async () => responseData(await api.get('/api/user/subscriptions'))
export const cancelSubscription = async (subscriptionId) => responseData(await api.put(`/api/user/subscriptions/${subscriptionId}/cancel`))
export const getPayments = async () => responseData(await api.get('/api/user/payments'))
