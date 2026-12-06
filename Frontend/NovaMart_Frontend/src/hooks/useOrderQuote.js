import { useEffect, useState } from 'react'
import { isDemoMode } from '../services/apiClient'
import { quoteOrder } from '../services/orderService'
import { getCartTotals } from '../store/useCartStore'

export function useOrderQuote(items, voucher) {
  const [state, setState] = useState(null)
  useEffect(() => {
    if (isDemoMode || !items.length) return
    const controller = new AbortController()
    quoteOrder(items, voucher, controller.signal).then(
      (quote) => setState({ items, voucher, quote }),
      (error) => {
        if (!controller.signal.aborted) setState({ items, voucher, error: error.message })
      },
    )
    return () => controller.abort()
  }, [items, voucher])
  if (isDemoMode || !items.length) return { quote: getCartTotals(items, voucher), error: '', pending: false }
  if (state?.items !== items || state?.voucher !== voucher) return { pending: true }
  return state
}
