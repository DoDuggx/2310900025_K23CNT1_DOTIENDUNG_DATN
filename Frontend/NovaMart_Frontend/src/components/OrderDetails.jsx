import { formatCurrency } from '../utils/format'
import { CartTotals } from '../pages/CartPage'

export const orderLabels = {
  PENDING: 'Chờ xác nhận', CONFIRMED: 'Đã xác nhận', SHIPPING: 'Đang giao',
  COMPLETED: 'Hoàn tất', CANCELLED: 'Đã hủy',
}
export const paymentLabels = {
  PENDING: 'Chờ thanh toán', PAID: 'Đã thanh toán', FAILED: 'Thanh toán thất bại',
  EXPIRED: 'Đã đóng thanh toán', REFUNDED: 'Đã hoàn tiền mô phỏng',
}
export const methodLabels = {
  COD: 'Thanh toán khi nhận hàng',
  SIMULATED: 'Thanh toán trực tuyến mô phỏng (lịch sử)',
  SEPAY_TEST: 'Chuyển khoản qua SePay (VietQR – Test Mode)',
}

export function OrderStatus({ status, paymentStatus }) {
  return <div className="order-status-pair">
    <span className={'status-pill ' + (status === 'CANCELLED' ? 'inactive' : 'in-stock')}>{orderLabels[status]}</span>
    <span className={'status-pill ' + (paymentStatus === 'FAILED' ? 'out-stock' : 'low-stock')}>{paymentLabels[paymentStatus]}</span>
  </div>
}

export default function OrderDetails({ order }) {
  return <div className="order-detail-layout">
    <section className="checkout-section">
      <h3>Thông tin người nhận</h3>
      <dl className="account-details">
        <div><dt>Người nhận</dt><dd>{order.recipientName}</dd></div>
        <div><dt>Điện thoại</dt><dd>{order.recipientPhone}</dd></div>
        <div><dt>Email</dt><dd>{order.recipientEmail}</dd></div>
        <div><dt>Địa chỉ</dt><dd>{order.shippingAddress}</dd></div>
        {order.note && <div><dt>Ghi chú</dt><dd>{order.note}</dd></div>}
        <div><dt>Phương thức</dt><dd>{methodLabels[order.paymentMethod] || order.paymentMethod}</dd></div>
      </dl>
      <h3>Sản phẩm</h3>
      {order.items.map((item) => <div className="order-line" key={item.productId}>
        <div><strong>{item.name}</strong><br/><small>{item.sku} · {item.quantity} × {formatCurrency(item.unitPrice)}</small></div>
        <strong>{formatCurrency(item.unitPrice * item.quantity)}</strong>
      </div>)}
    </section>
    <aside className="order-summary"><h3>Tổng tiền đơn hàng</h3>
      <CartTotals quote={{ ...order, total: order.totalAmount }} voucher={order.voucherCode}/>
      {order.payments.length > 0 && <div className="order-attempts">
        <h4>Lịch sử thanh toán</h4>
        {order.payments.map((payment) => <p key={payment.id}>{payment.provider} · {paymentLabels[payment.status]}</p>)}
      </div>}
    </aside>
  </div>
}
