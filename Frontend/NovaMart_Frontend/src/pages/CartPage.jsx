import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { ArrowRight, Minus, Plus, ShoppingBag, TicketPercent, Trash2 } from 'lucide-react'
import { useCartStore } from '../store/useCartStore'
import { useAuthStore } from '../store/useAuthStore'
import { useOrderQuote } from '../hooks/useOrderQuote'
import { quoteOrder } from '../services/orderService'
import { formatCurrency } from '../utils/format'
import { isDemoMode } from '../services/apiClient'

export function CartTotals({ quote, voucher }) {
  return <>
    <div className="summary-line"><span>Tạm tính</span><strong>{formatCurrency(quote.subtotal)}</strong></div>
    <div className="summary-line"><span>Phí giao hàng</span><strong>{quote.shipping === 0 ? 'Miễn phí' : formatCurrency(quote.shipping)}</strong></div>
    {quote.discount > 0 && <div className="summary-line discount-line"><span>Giảm giá{voucher && ' (' + voucher + ')'}</span><strong>−{formatCurrency(quote.discount)}</strong></div>}
    <div className="summary-total"><span>Tổng cộng</span><strong>{formatCurrency(quote.total)}</strong></div>
  </>
}

export default function CartPage() {
  const { items, voucher, applyVoucher, updateQuantity, removeItem, error, busy, refresh } = useCartStore()
  const { user, pending } = useAuthStore()
  const [voucherInput, setVoucherInput] = useState(voucher || '')
  const [voucherError, setVoucherError] = useState('')
  const [applying, setApplying] = useState(false)
  const { quote, error: quoteError, pending: quoting } = useOrderQuote(items, voucher)

  useEffect(() => {
    if (refresh && user?.role === 'CUSTOMER') void refresh()
  }, [refresh, user?.id, user?.role])

  const submitVoucher = async (event) => {
    event.preventDefault()
    if (applying) return
    const code = voucherInput.trim().toUpperCase()
    setVoucherError('')
    if (isDemoMode) {
      if (code && !applyVoucher(code)) setVoucherError('Mã giảm giá không hợp lệ.')
      if (!code) applyVoucher('')
      return
    }
    setApplying(true)
    try {
      await quoteOrder(items, code)
      setVoucherInput(code)
      applyVoucher(code)
    } catch (failure) {
      setVoucherError(failure.message)
    } finally {
      setApplying(false)
    }
  }

  if (!isDemoMode && (pending || (!items.length && busy))) {
    return <div className="container page-wrap" role="status">Đang tải giỏ hàng…</div>
  }
  if (!isDemoMode && user?.role !== 'CUSTOMER') {
    return <div className="container page-wrap"><section className="empty-state cart-empty">
      <div className="empty-icon"><ShoppingBag size={30}/></div><h2>Giỏ hàng của bạn</h2>
      <p>Đăng nhập bằng tài khoản khách hàng để dùng giỏ hàng đồng bộ.</p>
      {!user && <Link className="button button-dark" to="/dang-nhap" state={{ next: '/gio-hang' }}>Đăng nhập</Link>}
    </section></div>
  }

  return <div className="container page-wrap">
    <div className="breadcrumb"><Link to="/">Trang chủ</Link><span>/</span><strong>Giỏ hàng</strong></div>
    {!items.length ? <div className="empty-state cart-empty">
      <div className="empty-icon"><ShoppingBag size={30}/></div>
      {error ? <><p role="alert">{error}</p><button className="button button-outline" onClick={refresh}>Thử lại</button></>
        : <><h2>Giỏ hàng đang trống</h2><Link className="button button-dark" to="/san-pham">Khám phá sản phẩm <ArrowRight size={16}/></Link></>}
    </div> : <>
      <div className="page-title-row"><div><div className="eyebrow">YOUR SELECTION</div><h1>Giỏ hàng <em>của bạn.</em></h1><p>{items.length} sản phẩm trong giỏ hàng.</p></div>
        <Link to="/san-pham" className="text-link">Tiếp tục mua sắm <ArrowRight size={17}/></Link></div>
      {error && <p className="form-submit-error" role="alert">{error}</p>}
      <div className="cart-layout">
        <div className="cart-items-panel">
          <div className="cart-table-head"><span>SẢN PHẨM</span><span>ĐƠN GIÁ</span><span>SỐ LƯỢNG</span><span>TẠM TÍNH</span></div>
          {items.map((item) => <div className="cart-item" key={item.id}>
            <div className="cart-product">
              <Link to={'/san-pham/' + item.slug} state={{ productId: item.id }}>{item.image && <img src={item.image} alt={item.name}/>}</Link>
              <div><small>{item.brand}</small>
                <Link to={'/san-pham/' + item.slug} state={{ productId: item.id }}>{item.name}</Link>
                <span className="cart-sku">SKU: {item.sku}</span>
                {item.active === false && <small className="stock-out">Ngừng bán</small>}
                {item.active !== false && item.quantity > item.stockQty && <small className="stock-out">Còn {item.stockQty} sản phẩm</small>}
                <button className="remove-item" disabled={busy} onClick={() => removeItem(item.id)}><Trash2 size={13}/> Xóa</button>
              </div>
            </div>
            <strong className="cart-unit-price">{formatCurrency(item.price)}</strong>
            <div className="quantity-control cart-quantity">
              <button type="button" aria-label="Giảm số lượng" disabled={busy || item.quantity <= 1 || item.active === false || !item.stockQty}
                onClick={() => updateQuantity(item.id, Math.min(item.quantity - 1, item.stockQty))}><Minus size={13}/></button>
              <strong>{item.quantity}</strong>
              <button type="button" aria-label="Tăng số lượng" disabled={busy || item.active === false || item.quantity >= Math.min(999, item.stockQty)}
                onClick={() => updateQuantity(item.id, item.quantity + 1)}><Plus size={13}/></button>
            </div>
            <strong className="cart-line-total">{formatCurrency(item.price * item.quantity)}</strong>
          </div>)}
        </div>
        <aside className="order-summary"><h3>Tóm tắt đơn hàng</h3>
          <form className="voucher-box" onSubmit={submitVoucher}>
            <label htmlFor="voucher-code"><TicketPercent size={16}/> Mã ưu đãi</label>
            <div><input id="voucher-code" value={voucherInput} onChange={(event) => setVoucherInput(event.target.value)} placeholder="Nhập mã giảm giá" maxLength={64}/>
              <button type="submit" disabled={applying || busy}>Áp dụng</button></div>
            {voucherError && <small className="field-error" role="alert">{voucherError}</small>}
            {voucher && <small className="field-success">Đã áp dụng mã {voucher}</small>}
          </form>
          {quoting && <p role="status">Đang tính tổng tiền…</p>}
          {quoteError && <p className="form-submit-error" role="alert">{quoteError}</p>}
          {quote && <CartTotals quote={quote} voucher={voucher}/>}
          {quote && !busy && !applying && <Link className="button button-dark checkout-button" to="/thanh-toan">Tiến hành thanh toán <ArrowRight size={17}/></Link>}
        </aside>
      </div>
    </>}
  </div>
}
