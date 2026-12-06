import { useState } from 'react'
import { Link, Navigate, useLocation, useNavigate } from 'react-router-dom'
import { LockKeyhole, UserRound } from 'lucide-react'
import { loginAccount, registerAccount } from '../services/authService'
import { isDemoMode } from '../services/apiClient'
import { useAuthStore } from '../store/useAuthStore'
import { customerNext } from '../hooks/useCustomerCartAction'

export default function AuthPage({ registering = false }) {
  const location = useLocation()
  const navigate = useNavigate()
  const { user, start, notice } = useAuthStore()
  const [form, setForm] = useState({ fullName: '', email: '', password: '' })
  const [error, setError] = useState('')
  const [fields, setFields] = useState({})
  const [busy, setBusy] = useState(false)
  const next = location.state?.next
  const destination = next === '/admin' || customerNext(next) ? next : '/tai-khoan'
  const signedInDestination = destination === '/admin' && user?.role !== 'ADMIN' ? '/tai-khoan' : destination

  if (user && !isDemoMode) return <Navigate to={signedInDestination} replace/>

  const update = (name, value) => {
    setForm((current) => ({ ...current, [name]: value }))
    setError('')
    setFields((current) => ({ ...current, [name]: undefined }))
  }

  const submit = async (event) => {
    event.preventDefault()
    if (busy || isDemoMode) return
    setError('')
    setFields({})
    setBusy(true)
    try {
      const credentials = { email: form.email.trim(), password: form.password }
      if (registering) {
        await registerAccount({ ...credentials, fullName: form.fullName.trim() })
        navigate('/dang-nhap', { replace: true, state: { registered: true, next: destination } })
      } else {
        start(await loginAccount(credentials))
      }
    } catch (failure) {
      setError(failure.message)
      setFields(failure.fieldErrors ?? {})
    } finally {
      setBusy(false)
    }
  }

  return <main className="container auth-page">
    <section className="auth-card">
      <div className="auth-icon">{registering ? <UserRound size={22}/> : <LockKeyhole size={22}/>}</div>
      <h1>{registering ? 'Tạo tài khoản' : 'Đăng nhập'}</h1>
      {isDemoMode && <p role="status" className="demo-warning">Tính năng tài khoản khả dụng khi NovaMart kết nối Backend.</p>}
      {!registering && location.state?.registered && <p role="status" className="auth-success">Đăng ký thành công. Hãy đăng nhập để tiếp tục.</p>}
      {!registering && notice && <p role="status" className="demo-warning">{notice}</p>}
      {error && <p className="form-submit-error" role="alert">{error}</p>}
      <form onSubmit={submit}>
        {registering && <label className="form-field">Họ và tên
          <input autoComplete="name" value={form.fullName} maxLength={160} onChange={(event) => update('fullName', event.target.value)} required/>
          {fields.fullName && <small>{fields.fullName}</small>}
        </label>}
        <label className="form-field">Email
          <input type="email" autoComplete="email" value={form.email} maxLength={254} onChange={(event) => update('email', event.target.value)} required/>
          {fields.email && <small>{fields.email}</small>}
        </label>
        <label className="form-field">Mật khẩu
          <input type="password" autoComplete={registering ? 'new-password' : 'current-password'} value={form.password}
            minLength={registering ? 8 : undefined} maxLength={72} onChange={(event) => update('password', event.target.value)} required/>
          {fields.password && <small>{fields.password}</small>}
        </label>
        <button className="button button-dark auth-submit" disabled={busy || isDemoMode}>
          {busy ? 'Đang xử lý…' : registering ? 'Đăng ký' : 'Đăng nhập'}
        </button>
      </form>
      <p className="auth-alternate">{registering ? 'Đã có tài khoản?' : 'Chưa có tài khoản?'}{' '}
        <Link to={registering ? '/dang-nhap' : '/dang-ky'} state={{ next: destination }}>
          {registering ? 'Đăng nhập' : 'Đăng ký'}
        </Link>
      </p>
    </section>
  </main>
}
