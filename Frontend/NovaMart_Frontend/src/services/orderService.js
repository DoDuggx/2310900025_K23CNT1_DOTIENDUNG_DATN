import { apiRequest, isDemoMode } from './apiClient'
import { useAuthStore } from '../store/useAuthStore'

const attempts = new Map()

export function sePayOptions(signal) {
  return apiRequest('/payments/sepay/options', { signal })
}

export function sePayInstructions(orderId, signal) {
  return apiRequest('/orders/' + orderId + '/sepay', { authenticated: true, signal })
}

export function retrySePay(orderId) {
  return apiRequest('/orders/' + orderId + '/sepay/retry', { method: 'POST', authenticated: true })
}

export function orderItems(items) {
  return items.map(({ id, quantity }) => ({ productId: String(id), quantity }))
}

export function quoteOrder(items, voucherCode, signal) {
  return apiRequest('/checkout/quote', {
    method: 'POST', authenticated: true, signal,
    body: JSON.stringify({ items: orderItems(items), voucherCode }),
  })
}

export async function createOrder(payload) {
  if (isDemoMode) {
    const id = 'NM-DEMO-' + Date.now()
    return { id, demo: true, orderCode: id }
  }

  const owner = useAuthStore.getState().user?.id
  const digest = await crypto.subtle.digest('SHA-256', new TextEncoder().encode(JSON.stringify(payload)))
  const hash = Array.from(new Uint8Array(digest), (byte) => byte.toString(16).padStart(2, '0')).join('')
  const keyName = 'novamart-order-v3:' + owner + ':' + hash
  let key = attempts.get(keyName)
  try { key ||= sessionStorage.getItem(keyName) } catch { /* Retry in this tab using memory. */ }
  if (!key) key = crypto.randomUUID()
  attempts.set(keyName, key)
  try { sessionStorage.setItem(keyName, key) } catch { /* In-memory retry. */ }

  function clearAttempt() {
    attempts.delete(keyName)
    try { sessionStorage.removeItem(keyName) } catch { /* In-memory retry. */ }
  }

  try {
    const order = await apiRequest('/orders', {
      method: 'POST', authenticated: true, headers: { 'Idempotency-Key': key }, body: JSON.stringify(payload),
    })
    if (!order?.id) throw new Error('Hệ thống chưa trả mã định danh đơn hàng.')
    clearAttempt()
    return order
  } catch (error) {
    if ([400, 409, 422].includes(error.status)) clearAttempt()
    throw error
  }
}

export function listOrders(page, signal) {
  return apiRequest('/orders?page=' + page, { authenticated: true, signal })
}

export function getOrder(id, signal) {
  return apiRequest('/orders/' + encodeURIComponent(id), { authenticated: true, signal })
}

export function cancelOrder(id) {
  return apiRequest('/orders/' + encodeURIComponent(id) + '/cancel', { method: 'POST', authenticated: true })
}

export function initiatePayment(orderId) {
  return apiRequest('/payments/initiate', {
    method: 'POST', authenticated: true, body: JSON.stringify({ orderId, provider: 'SIMULATED' }),
  })
}

export function simulatePayment(id, outcome) {
  return apiRequest('/payments/' + encodeURIComponent(id) + '/simulate', {
    method: 'POST', authenticated: true, body: JSON.stringify({ outcome }),
  })
}
