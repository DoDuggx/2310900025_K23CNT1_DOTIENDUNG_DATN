import { useCallback, useEffect, useState } from 'react'
import { Link, useLocation, useParams } from 'react-router-dom'
import { CheckCircle2 } from 'lucide-react'
import { cancelOrder, getOrder, listOrders } from '../services/orderService'
import { formatCurrency } from '../utils/format'
import OrderDetails, { OrderStatus } from '../components/OrderDetails'
import SePayPanel from '../components/SePayPanel'

export function OrderPagination({ page, onPage }) {
  if (!page || page.totalElements <= page.size) return null
  return <div className="order-actions">
    <button className="button button-outline" disabled={page.number === 0} onClick={() => onPage(page.number - 1)}>Trang trước</button>
    <span>Trang {page.number + 1} / {Math.ceil(page.totalElements / page.size)}</span>
    <button className="button button-outline" disabled={(page.number + 1) * page.size >= page.totalElements}
      onClick={() => onPage(page.number + 1)}>Trang sau</button>
  </div>
}

export function OrderRows({ page, renderLink }) {
  if (!page?.content.length) return <p className="table-empty">Chưa có đơn hàng phù hợp.</p>
  return <div className="admin-table-wrap"><table className="admin-table commerce-table">
    <thead><tr><th>Mã đơn</th><th>Ngày đặt</th><th>Đơn hàng / Thanh toán</th><th>Tổng tiền</th><th>Chi tiết</th></tr></thead>
    <tbody>{page.content.map((order) => <tr key={order.id}>
      <td><strong>{order.orderCode}</strong></td><td>{new Date(order.createdAt).toLocaleString('vi-VN')}</td>
      <td><OrderStatus {...order}/></td><td>{formatCurrency(order.totalAmount)}</td><td>{renderLink(order)}</td>
    </tr>)}</tbody>
  </table></div>
}

export default function OrdersPage() {
  const [number, setNumber] = useState(0)
  const [result, setResult] = useState(null)

  useEffect(() => {
    const controller = new AbortController()
    listOrders(number, controller.signal).then(
      (page) => setResult({ page }),
      (error) => { if (!controller.signal.aborted) setResult({ error: error.message }) },
    )
    return () => controller.abort()
  }, [number])

  return <div className="container page-wrap">
    <div className="page-title-row"><h1>Lịch sử <em>đơn hàng</em></h1><Link to="/tai-khoan" className="text-link">Tài khoản</Link></div>
    {!result ? <p role="status">Đang tải đơn hàng…</p> : result.error ? <p role="alert">{result.error}</p> :
      <section className="admin-table-panel">
        <OrderRows page={result.page} renderLink={(order) => <Link className="text-link" to={'/don-hang/' + order.id}>Xem đơn</Link>}/>
        <OrderPagination page={result.page} onPage={(page) => { setResult(null); setNumber(page) }}/>
      </section>}
  </div>
}

export function CustomerOrderPage() {
  const { id } = useParams()
  const location = useLocation()
  const [data, setData] = useState(null)
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  const refreshOrder = useCallback(async (signal) => {
    const order = await getOrder(id, signal)
    if (!signal?.aborted) setData(order)
  }, [id])

  useEffect(() => {
    const controller = new AbortController()
    getOrder(id, controller.signal).then(setData,
      (failure) => { if (!controller.signal.aborted) setError(failure.message) })
    return () => controller.abort()
  }, [id])

  async function action(operation) {
    if (busy) return
    setBusy(true)
    setError('')
    try { await operation() } catch (failure) { setError(failure.message) } finally { setBusy(false) }
  }

  if (!data) return <div className="container page-wrap">
    {error ? <><p role="alert">{error}</p><Link to="/don-hang">Về lịch sử đơn hàng</Link></> : <p role="status">Đang tải đơn hàng…</p>}
  </div>

  const isSePay = data.paymentMethod === 'SEPAY_TEST'

  return <div className="container page-wrap">
    <div className="page-title-row"><div>
      {location.state?.placed && <p role="status" className="admin-notice order-inline-status"><CheckCircle2 size={16}/> Đặt hàng thành công</p>}
      <h1>Chi tiết <em>đơn hàng</em></h1><p>Mã đơn <strong>{data.orderCode}</strong></p>
    </div><Link className="text-link" to="/don-hang">Lịch sử đơn hàng</Link></div>
    <OrderStatus {...data}/>
    {error && <p role="alert" className="form-submit-error">{error}</p>}
    {isSePay && <SePayPanel key={data.id} order={data} refreshOrder={refreshOrder}/>}
    <OrderDetails order={data}/>
    {data.status === 'PENDING' && !(isSePay && data.paymentStatus === 'PAID') && <div className="order-actions">
      <button className="button button-outline" disabled={busy} onClick={() => {
        if (window.confirm('Hủy đơn hàng này?')) void action(async () => { setData(await cancelOrder(data.id)) })
      }}>Hủy đơn</button>
    </div>}
  </div>
}
