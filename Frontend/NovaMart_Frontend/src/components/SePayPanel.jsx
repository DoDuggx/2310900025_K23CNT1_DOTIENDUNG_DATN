import { useEffect, useState } from 'react'
import { CreditCard } from 'lucide-react'
import { retrySePay, sePayInstructions } from '../services/orderService'
import { formatCurrency } from '../utils/format'
import { paymentLabels } from './OrderDetails'

export default function SePayPanel({ order, refreshOrder }) {
  const [instructions, setInstructions] = useState(null)
  const [error, setError] = useState('')
  const [copyStatus, setCopyStatus] = useState('')
  const [retrying, setRetrying] = useState(false)
  const [revision, setRevision] = useState(0)
  const [missingQr, setMissingQr] = useState('')
  const { id, status, paymentStatus } = order
  const active = status === 'PENDING' && paymentStatus !== 'PAID'

  useEffect(() => {
    if (!active || retrying) return
    const controller = new AbortController()
    let next
    async function poll() {
      try {
        const current = await sePayInstructions(id, controller.signal)
        if (controller.signal.aborted) return
        setInstructions(current)
        setError('')
        if (current.status === 'PAID') await refreshOrder(controller.signal)
        if (current.status !== 'PENDING') return
      } catch (failure) {
        if (!controller.signal.aborted) setError(failure.message)
        if ([401, 403, 404].includes(failure.status)) return
      }
      if (!controller.signal.aborted) next = window.setTimeout(poll, 4000)
    }
    void poll()
    return () => { controller.abort(); window.clearTimeout(next) }
  }, [active, id, refreshOrder, retrying, revision])

  async function retry() {
    if (retrying) return
    setRetrying(true)
    setError('')
    try {
      setInstructions(await retrySePay(id))
      await refreshOrder()
      setRevision((value) => value + 1)
    } catch (failure) {
      setError(failure.message)
    } finally {
      setRetrying(false)
    }
  }

  async function copy() {
    try {
      await navigator.clipboard.writeText(
        [instructions.bank, instructions.accountNumber, instructions.accountHolder, instructions.amount, instructions.code].join('\n'),
      )
      setCopyStatus('Đã sao chép thông tin chuyển khoản.')
    } catch {
      setCopyStatus('Không sao chép tự động được. Bạn có thể chọn thông tin bên trên để sao chép.')
    }
  }

  const effective = active ? instructions?.status ?? paymentStatus : paymentStatus
  const showTransfer = active && instructions?.status === 'PENDING'
  const qr = showTransfer ? 'https://vietqr.app/img?' + new URLSearchParams({
    acc: instructions.accountNumber, bank: 'MBBank', amount: instructions.amount,
    des: instructions.code, template: 'compact',
  }) : null

  return <section className="checkout-section simulation-panel sepay-panel">
    <h3><CreditCard size={20}/> SePay Test Mode</h3>
    <p>Chỉ dùng trong môi trường thử nghiệm. Không chuyển tiền thật.</p>
    <p role="status"><strong>{paymentLabels[effective]}</strong></p>
    {showTransfer && <div className="sepay-instructions">
      {missingQr === qr ? <p>Không tải được ảnh QR. Dùng thông tin thử nghiệm bên cạnh.</p> :
        <img src={qr} onError={() => setMissingQr(qr)} alt="Mã QR chuyển khoản SePay thử nghiệm" referrerPolicy="no-referrer"/>}
      <div>
        <dl className="account-details">
          <div><dt>Ngân hàng</dt><dd>{instructions.bank}</dd></div>
          <div><dt>Số tài khoản</dt><dd>{instructions.accountNumber}</dd></div>
          <div><dt>Chủ tài khoản</dt><dd>{instructions.accountHolder}</dd></div>
          <div><dt>Số tiền</dt><dd>{formatCurrency(instructions.amount)}</dd></div>
          <div><dt>Nội dung chuyển khoản</dt><dd><strong>{instructions.code}</strong></dd></div>
          <div><dt>Hết hạn</dt><dd>{new Date(instructions.expiresAt).toLocaleString('vi-VN')}</dd></div>
        </dl>
        <button type="button" className="button button-outline" onClick={copy}>Sao chép thông tin</button>
        {copyStatus && <p role="status">{copyStatus}</p>}
      </div>
    </div>}
    {active && effective === 'EXPIRED' && <button type="button" className="button button-outline" disabled={retrying}
      onClick={retry}>{retrying ? 'Đang tạo mã…' : 'Thử lại thanh toán'}</button>}
    {error && <p className="form-submit-error" role="alert">{error}</p>}
  </section>
}
