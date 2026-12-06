import { useLocation, useNavigate } from 'react-router-dom'
import { isDemoMode } from '../services/apiClient'
import { useAuthStore } from '../store/useAuthStore'

export function customerNext(path) {
  return ['/', '/san-pham', '/gio-hang', '/thanh-toan', '/don-hang'].includes(path)
    || (typeof path === 'string' && /^\/(?:san-pham|don-hang)\/[a-z0-9-]+$/.test(path))
}

export function useCustomerCartAction() {
  const location = useLocation()
  const navigate = useNavigate()
  const { user, pending } = useAuthStore()
  return () => {
    if (isDemoMode) return true
    if (pending || user?.role === 'ADMIN') return false
    if (!user) {
      navigate('/dang-nhap', { state: { next: location.pathname } })
      return false
    }
    return user.role === 'CUSTOMER'
  }
}
