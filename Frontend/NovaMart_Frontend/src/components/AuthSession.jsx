import { useEffect } from 'react'
import { Link, Navigate, useLocation } from 'react-router-dom'
import { getCurrentAccount } from '../services/authService'
import { isDemoMode } from '../services/apiClient'
import { useAuthStore } from '../store/useAuthStore'

export function AuthSessionMonitor() {
  const { accessToken, expiresAt, pending, finishRestore, end } = useAuthStore()

  useEffect(() => {
    if (!accessToken || isDemoMode) return
    const timeout = window.setTimeout(() => end(true, accessToken), Math.max(0, Date.parse(expiresAt) - Date.now()))
    return () => window.clearTimeout(timeout)
  }, [accessToken, expiresAt, end])

  useEffect(() => {
    if (!accessToken || !pending || isDemoMode) return
    const controller = new AbortController()
    getCurrentAccount(controller.signal).then(
      (user) => finishRestore(accessToken, user),
      (error) => { if (!controller.signal.aborted) end(error.status === 401, accessToken) },
    )
    return () => controller.abort()
  }, [accessToken, pending, finishRestore, end])

  return null
}

export function RequireAdmin({ children }) {
  const { user, pending } = useAuthStore()
  if (isDemoMode) return <Navigate to="/dang-nhap" replace state={{ next: '/admin' }}/>
  if (pending) return <p className="container page-wrap" role="status">Đang kiểm tra phiên đăng nhập…</p>
  if (!user) return <Navigate to="/dang-nhap" replace state={{ next: '/admin' }}/>
  if (user.role !== 'ADMIN') {
    return <main className="container page-wrap"><section className="empty-state">
      <h1>Truy cập bị từ chối</h1><p>Khu vực này dành cho tài khoản quản trị viên.</p>
      <Link className="button button-dark" to="/tai-khoan">Về tài khoản</Link>
    </section></main>
  }
  return children
}

export function RequireCustomer({ children, allowDemo = false }) {
  const location = useLocation()
  const { user, pending } = useAuthStore()
  if (isDemoMode && allowDemo) return children
  if (pending && !isDemoMode) return <p className="container page-wrap" role="status">Đang kiểm tra phiên đăng nhập…</p>
  if (!user || isDemoMode) return <Navigate to="/dang-nhap" replace state={{ next: location.pathname }}/>
  if (user.role !== 'CUSTOMER') {
    return <div className="container page-wrap"><section className="empty-state">
      <p>Tính năng này dành cho tài khoản khách hàng.</p><Link to="/tai-khoan">Về tài khoản</Link>
    </section></div>
  }
  return children
}
