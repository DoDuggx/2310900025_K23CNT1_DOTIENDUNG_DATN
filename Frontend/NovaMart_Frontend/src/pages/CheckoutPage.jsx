import { useEffect, useRef, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { ArrowLeft, ArrowRight, CheckCircle2, CreditCard, Truck } from 'lucide-react'
import { useCartStore } from '../store/useCartStore'
import { useAuthStore } from '../store/useAuthStore'
import { useOrderQuote } from '../hooks/useOrderQuote'
import { isDemoMode } from '../services/apiClient'
import { createOrder, orderItems, sePayOptions } from '../services/orderService'
import { formatCurrency } from '../utils/format'
import { CartTotals } from './CartPage'

export default function CheckoutPage() {
  const user = useAuthStore((state) => state.user)
  const { items, voucher, clearCart, refresh, busy: cartBusy } = useCartStore()
  const { quote, error: quoteError, pending } = useOrderQuote(items, voucher)
  const [form, setForm] = useState({ recipientName: user?.fullName || '', recipientPhone: '',
    recipientEmail: user?.email || '', shippingAddress: '', note: '', paymentMethod: 'COD' })
  const [result, setResult] = useState(null)
  const [errors, setErrors] = useState({})
  const [busy, setBusy] = useState(false)
  const [sePayEnabled, setSePayEnabled] = useState(false)
  const active = useRef(false)
  const navigate = useNavigate()

  useEffect(() => {
    if (isDemoMode) return
    const controller = new AbortController()
    sePayOptions(controller.signal).then(
      (settings) => { if (!controller.signal.aborted) setSePayEnabled(settings.enabled) },
      () => {},
    )
    return () => controller.abort()
  }, [])

  function update(field, value) {
    setForm((previous) => ({ ...previous, [field]: value }))
    setErrors((previous) => ({ ...previous, [field]: undefined, submit: undefined }))
  }

  async function submit(event) {
    event.preventDefault()
    if (active.current || !quote || !items.length) return
    const recipientPhone = form.recipientPhone.replace(/[\s.-]/g, '')
    if (!/^(?:0|\+84)[1-9][0-9]{8}$/.test(recipientPhone)) {
      setErrors({ recipientPhone: 'Số điện thoại chưa đúng định dạng.' })
      return
    }
    active.current = true
    setBusy(true)
    try {
      const order = await createOrder({
        recipientName: form.recipientName.trim(), recipientPhone,
        recipientEmail: form.recipientEmail.trim(), shippingAddress: form.shippingAddress.trim(),
        note: form.note.trim(), paymentMethod: form.paymentMethod,
        items: orderItems(items), voucherCode: voucher,
      })
      if (isDemoMode) {
        clearCart()
        setResult(order)
      } else {
        void refresh()
        navigate('/don-hang/' + order.id, { replace: true, state: { placed: true } })
      }
    } catch (error) {
      setErrors({ ...error.fieldErrors, submit: error.message })
    } finally {
      active.current = false
      setBusy(false)
    }
  }

  if (result) return <div className="container page-wrap"><div className="success-panel">
    <div className="success-icon"><CheckCircle2 size={34}/></div><h1>Cảm ơn bạn đã chọn NovaMart.</h1>
    <p>Mã tham chiếu: <strong>{result.orderCode}</strong></p>
    <p className="demo-warning">Đơn hàng minh họa của chế độ demo.</p>
    <Link className="button button-dark" to="/san-pham">Tiếp tục mua sắm</Link>
  </div></div>

  if (!items.length) return <div className="container page-wrap"><div className="empty-state">
    <h2>{cartBusy ? 'Đang tải giỏ hàng…' : 'Chưa có sản phẩm để thanh toán'}</h2>
    <Link className="button button-dark" to="/gio-hang">Quay lại giỏ hàng</Link>
  </div></div>

  const fields = [
    ['recipientName', 'Họ và tên', 'text', 2, 160],
    ['recipientPhone', 'Số điện thoại', 'tel', 9, 24],
    ['recipientEmail', 'Email', 'email', 3, 254],
    ['shippingAddress', 'Địa chỉ nhận hàng', 'text', 8, 500],
  ]

  return <div className="container page-wrap">
    <div className="breadcrumb"><Link to="/">Trang chủ</Link><span>/</span><Link to="/gio-hang">Giỏ hàng</Link><span>/</span><strong>Thanh toán</strong></div>
    <div className="page-title-row"><div><h1>Hoàn tất <em>đơn hàng.</em></h1><p>Kiểm tra thông tin nhận hàng và phương thức thanh toán.</p></div>
      <Link to="/gio-hang" className="text-link"><ArrowLeft size={15}/> Quay lại giỏ hàng</Link></div>
    <form className="checkout-layout" onSubmit={submit}>
      <div className="checkout-main">
        <section className="checkout-section">
          <div className="checkout-section-title"><span>01</span><h3>Thông tin người nhận</h3></div>
          <div className="form-grid">{fields.map(([field, label, type, minLength, maxLength]) => (
            <label key={field} className={'form-field ' + (field === 'shippingAddress' ? 'full' : '')}>
              {label}<input type={type} minLength={minLength} maxLength={maxLength} value={form[field]} required
                onChange={(event) => update(field, event.target.value)}/>
              {errors[field] && <small>{errors[field]}</small>}
            </label>
          ))}
            <label className="form-field full">Ghi chú<textarea rows="3" maxLength={1000} value={form.note}
              onChange={(event) => update('note', event.target.value)}/></label>
          </div>
        </section>
        <section className="checkout-section">
          <div className="checkout-section-title"><span>02</span><h3>Phương thức thanh toán</h3></div>
          <div className="payment-options">
            <label className={form.paymentMethod === 'COD' ? 'selected' : ''}>
              <input type="radio" name="payment" checked={form.paymentMethod === 'COD'} onChange={() => update('paymentMethod', 'COD')}/>
              <span className="payment-icon"><Truck/></span><span><strong>Thanh toán khi nhận hàng (COD)</strong></span>
            </label>
            {sePayEnabled && <label className={form.paymentMethod === 'SEPAY_TEST' ? 'selected' : ''}>
              <input type="radio" name="payment" checked={form.paymentMethod === 'SEPAY_TEST'} onChange={() => update('paymentMethod', 'SEPAY_TEST')}/>
              <span className="payment-icon"><CreditCard/></span>
              <span><strong>Thanh toán chuyển khoản – SePay Test Mode</strong><small>Chỉ dùng tài khoản thử nghiệm.</small></span>
            </label>}
            {quote?.simulationEnabled && <label className={form.paymentMethod === 'SIMULATED' ? 'selected' : ''}>
              <input type="radio" name="payment" checked={form.paymentMethod === 'SIMULATED'} onChange={() => update('paymentMethod', 'SIMULATED')}/>
              <span className="payment-icon"><CreditCard/></span><span><strong>Thanh toán trực tuyến mô phỏng</strong><small>Chỉ dành cho môi trường thử nghiệm. Không phát sinh giao dịch tiền thật.</small></span>
            </label>}
          </div>
        </section>
        {errors.submit && <p className="form-submit-error" role="alert">{errors.submit}</p>}
      </div>
      <aside className="order-summary checkout-summary">
        <h3>Đơn hàng của bạn</h3>
        <div className="checkout-products">{items.map((item) => <div className="checkout-product" key={item.id}>
          {item.image && <img src={item.image} alt=""/>}<div><strong>{item.name}</strong><small>{item.quantity} × {formatCurrency(item.price)}</small></div>
        </div>)}</div>
        {pending && <p role="status">Đang báo giá…</p>}
        {quoteError && <p className="form-submit-error" role="alert">{quoteError}</p>}
        {quote && <CartTotals quote={quote} voucher={voucher}/>}
        <button type="submit" className="button button-dark checkout-button" disabled={busy || cartBusy || !quote}>
          {busy ? 'Đang xử lý…' : 'Xác nhận đặt hàng'} <ArrowRight size={16}/>
        </button>
      </aside>
    </form>
  </div>
}
