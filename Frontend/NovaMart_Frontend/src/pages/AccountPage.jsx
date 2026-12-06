import { Link, Navigate } from 'react-router-dom'
import { LogOut, UserRound } from 'lucide-react'
import { useAuthStore } from '../store/useAuthStore'
import { isDemoMode } from '../services/apiClient'

export default function AccountPage() {
  const { user, pending, end } = useAuthStore()
  if (isDemoMode) return <Navigate to="/dang-nhap" replace/>
  if (pending) return <p className="container page-wrap" role="status">Đang tải tài khoản…</p>
  if (!user) return <Navigate to="/dang-nhap" replace/>

  return <main className="container auth-page">
    <section className="auth-card">
      <div className="auth-icon"><UserRound size={22}/></div>
      <h1>Tài khoản của tôi</h1>
      <dl className="account-details">
        <div><dt>Họ và tên</dt><dd>{user.fullName}</dd></div>
        <div><dt>Email</dt><dd>{user.email}</dd></div>
        <div><dt>Vai trò</dt><dd>{user.role}</dd></div>
      </dl>
      <div className="account-actions">
        {user.role === 'ADMIN' && <Link className="button button-dark" to="/admin">Quản trị sản phẩm</Link>}
        {user.role === 'CUSTOMER' && <Link className="button button-dark" to="/don-hang">Lịch sử đơn hàng</Link>}
        <button className="button button-outline" onClick={() => end()}><LogOut size={16}/> Đăng xuất</button>
      </div>
    </section>
  </main>
}
