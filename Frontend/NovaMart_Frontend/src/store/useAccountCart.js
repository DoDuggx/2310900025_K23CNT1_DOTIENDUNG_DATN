import { create } from 'zustand'
import { apiRequest } from '../services/apiClient'
import { useAuthStore } from './useAuthStore'

const empty = { items: [], voucher: null, error: '', busy: false }
let queue = Promise.resolve()

export const useAccountCart = create((set, get) => {
  function request(path, method = 'GET', payload) {
    const { accessToken, user } = useAuthStore.getState()
    if (user?.role !== 'CUSTOMER') return Promise.resolve(false)
    const operation = async () => {
      if (useAuthStore.getState().accessToken !== accessToken) return false
      set({ busy: true, error: '' })
      try {
        const { items } = await apiRequest(path, {
          authenticated: true, method, ...(payload && { body: JSON.stringify(payload) }),
        })
        if (useAuthStore.getState().accessToken !== accessToken) return false
        set({ items, voucher: items.length ? get().voucher : null })
        return true
      } catch (error) {
        if (useAuthStore.getState().accessToken === accessToken) set({ error: error.message })
        return false
      } finally {
        if (useAuthStore.getState().accessToken === accessToken) set({ busy: false })
      }
    }
    queue = queue.then(operation)
    return queue
  }
  return {
    ...empty,
    refresh: () => request('/cart'),
    addItem: (product, quantity = 1) => request('/cart/items', 'POST', { productId: product.id, quantity }),
    updateQuantity: (productId, quantity) => request('/cart/items/' + encodeURIComponent(productId), 'PUT', { quantity }),
    removeItem: (productId) => request('/cart/items/' + encodeURIComponent(productId), 'DELETE'),
    applyVoucher: (voucher) => set({ voucher: voucher || null }),
    getCount: () => get().items.reduce((total, item) => total + item.quantity, 0),
  }
})

useAuthStore.subscribe((next, previous) => {
  if (next.user?.id === previous.user?.id && next.accessToken === previous.accessToken) return
  useAccountCart.setState(empty)
  if (next.user?.role === 'CUSTOMER') void useAccountCart.getState().refresh()
})
