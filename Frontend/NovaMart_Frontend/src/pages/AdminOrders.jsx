import { useEffect, useState } from 'react'
import { apiRequest } from '../services/apiClient'
import { formatCurrency, formatNumber } from '../utils/format'
import OrderDetails, { orderLabels, OrderStatus } from '../components/OrderDetails'
import { OrderPagination, OrderRows } from './OrdersPage'

const transitions = {
  PENDING: ['CONFIRMED', 'CANCELLED'],
  CONFIRMED: ['SHIPPING', 'CANCELLED'],
  SHIPPING: ['COMPLETED'],
}
const actionLabels = { CONFIRMED: 'Xác nhận đơn', CANCELLED: 'Hủy đơn', SHIPPING: 'Chuyển sang giao hàng', COMPLETED: 'Hoàn tất đơn' }

export function AdminOrderStats() {
  const [state, setState] = useState(null)
  useEffect(() => {
    const controller = new AbortController()
    apiRequest('/admin/dashboard', { authenticated: true, signal: controller.signal }).then(
      (stats) => setState({ stats }),
      (error) => { if (!controller.signal.aborted) setState({ error: error.message }) },
    )
    return () => controller.abort()
  }, [])
  if (!state) return <p role="status">Đang tải thống kê…</p>
  if (state.error) return <p role="alert">{state.error}</p>
  const { stats } = state
  return <div className="admin-stats">{[
    ['Tổng số đơn', formatNumber(stats.totalOrders)], ['Đơn chờ xác nhận', formatNumber(stats.pendingOrders)],
    ['Đơn hoàn tất', formatNumber(stats.completedOrders)], ['Doanh thu đơn hoàn tất', formatCurrency(stats.completedRevenue)],
  ].map(([label, value]) => <div className="admin-stat-card" key={label}><span>{label}</span><strong>{value}</strong></div>)}</div>
}

export default function AdminOrders() {
  const [search, setSearch] = useState('')
  const [filter, setFilter] = useState({ keyword: '', status: '', page: 0, revision: 0 })
  const [result, setResult] = useState(null)
  const [detail, setDetail] = useState(null)
  const [busy, setBusy] = useState(false)
  const [notice, setNotice] = useState('')
  const [error, setError] = useState('')

  useEffect(() => {
    const controller = new AbortController()
    const params = new URLSearchParams({ page: filter.page })
    if (filter.keyword) params.set('keyword', filter.keyword)
    if (filter.status) params.set('status', filter.status)
    apiRequest('/admin/orders?' + params, { authenticated: true, signal: controller.signal }).then(
      (page) => setResult({ page, filter }),
      (failure) => { if (!controller.signal.aborted) setResult({ error: failure.message, filter }) },
    )
    return () => controller.abort()
  }, [filter])

  async function open(id) {
    setBusy(true)
    setError('')
    setNotice('')
    try { setDetail(await apiRequest('/admin/orders/' + id, { authenticated: true })) }
    catch (failure) { setError(failure.message) }
    finally { setBusy(false) }
  }

  async function changeStatus(status) {
    if (busy || (status === 'CANCELLED' && !window.confirm('Hủy đơn và hoàn tồn kho?'))) return
    setBusy(true)
    setNotice('')
    setError('')
    try {
      const updated = await apiRequest('/admin/orders/' + detail.id + '/status', {
        method: 'PUT', authenticated: true, body: JSON.stringify({ status }),
      })
      setDetail(updated)
      setNotice('Đã cập nhật: ' + orderLabels[updated.status])
      setFilter((previous) => ({ ...previous, revision: previous.revision + 1 }))
    } catch (failure) { setError(failure.message) } finally { setBusy(false) }
  }

  return <section className="admin-table-panel">
    <div className="admin-table-heading"><div><h3>Đơn hàng từ MySQL</h3><p>Tìm theo mã đơn hoặc lọc theo trạng thái.</p></div></div>
    <form className="admin-table-tools" onSubmit={(event) => {
      event.preventDefault()
      setFilter((previous) => ({ ...previous, keyword: search.trim(), page: 0 }))
    }}>
      <label><input aria-label="Tìm mã đơn" placeholder="Nhập mã đơn" value={search} maxLength={40} onChange={(event) => setSearch(event.target.value)}/></label>
      <button className="admin-filter-btn" type="submit">Tìm đơn</button>
      <select className="admin-filter-btn" aria-label="Lọc trạng thái đơn" value={filter.status}
        onChange={(event) => setFilter((previous) => ({ ...previous, status: event.target.value, page: 0 }))}>
        <option value="">Tất cả trạng thái</option>
        {Object.entries(orderLabels).map(([value, label]) => <option value={value} key={value}>{label}</option>)}
      </select>
    </form>
    {result?.filter !== filter ? <p className="table-empty" role="status">Đang tải đơn hàng…</p> : result.error
      ? <p role="alert" className="form-submit-error">{result.error}</p> : <>
        <OrderRows page={result.page} renderLink={(order) => <button className="admin-filter-btn" disabled={busy}
          onClick={() => void open(order.id)}>Xem đơn</button>}/>
        <OrderPagination page={result.page} onPage={(page) => setFilter((previous) => ({ ...previous, page }))}/>
      </>}
    {error && <p className="form-submit-error" role="alert">{error}</p>}
    {detail && <section className="admin-order-detail">
      <div className="admin-table-heading"><h3>Đơn {detail.orderCode}</h3>
        <button className="admin-filter-btn" disabled={busy} onClick={() => setDetail(null)}>Đóng chi tiết</button>
      </div>
      <OrderStatus {...detail}/>
      {notice && <p className="admin-notice" role="status">{notice}</p>}
      <div className="order-actions">{(transitions[detail.status] || []).map((status) =>
        <button className="button button-outline" key={status} disabled={busy ||
          (status === 'CONFIRMED' && detail.paymentMethod !== 'COD' && detail.paymentStatus !== 'PAID')}
          onClick={() => void changeStatus(status)}>{actionLabels[status]}</button>)}</div>
      <OrderDetails order={detail}/>
    </section>}
  </section>
}
