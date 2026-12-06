import { useState } from 'react'
import { ArrowUpRight, Check, ImageIcon, ShoppingBag } from 'lucide-react'
import { Link } from 'react-router-dom'
import { formatCurrency } from '../utils/format'

const compatibilityLabels = {
  compatible: 'Tương thích',
  conditional: 'Tương thích có điều kiện',
  incompatible: 'Không tương thích',
  unknown: 'Chưa đủ dữ liệu xác minh',
}

const availableCompatibility = ['compatible', 'conditional']
const validSlug = /^[a-z0-9]+(?:-[a-z0-9]+)*$/
const list = (value) => Array.isArray(value) ? value : []

function acceptedUrl(value, relative = false) {
  if (typeof value !== 'string') return null
  if (relative && /^\/(?![\\/])/.test(value)) return value
  try {
    const url = new URL(value)
    return ['https:', 'http:'].includes(url.protocol) && !url.username && !url.password ? url.href : null
  } catch {
    return null
  }
}

export function isAiProduct(product) {
  return typeof product?.id === 'string' && /^[1-9][0-9]{0,18}$/.test(product.id)
    && typeof product.slug === 'string' && validSlug.test(product.slug)
    && typeof product.name === 'string' && product.name.trim()
    && Number.isSafeInteger(product.price) && product.price >= 0
    && Number.isSafeInteger(product.stockQty) && product.stockQty >= 0
}

function AiProductImage({ product }) {
  const [failed, setFailed] = useState(false)
  const source = acceptedUrl(product.image, true)
  return source && !failed
    ? <img src={source} alt="" loading="lazy" onError={() => setFailed(true)}/>
    : <ImageIcon size={25} aria-hidden="true"/>
}

function CompatibilityDetails({ accessory }) {
  const sources = list(accessory.evidence).flatMap((source) => {
    const url = acceptedUrl(source?.url)
    return url && typeof source.publisher === 'string' && typeof source.model === 'string' ? [{ ...source, url }] : []
  })
  const conditions = list(accessory.conditions).filter((condition) => typeof condition === 'string' && condition.trim())
  return <div className="nova-ai-compat">
    <span className={`nova-ai-compat-label ${accessory.compatibilityStatus}`}>{compatibilityLabels[accessory.compatibilityStatus]}</span>
    {typeof accessory.reason === 'string' && accessory.reason && <p>{accessory.reason}</p>}
    {conditions.length > 0 && <ul>{conditions.map((condition) => <li key={condition}>{condition}</li>)}</ul>}
    {sources.length > 0 && <details>
      <summary>Căn cứ kỹ thuật</summary>
      <ul>{sources.map((source) => <li key={source.url}>
        <a href={source.url} target="_blank" rel="noopener noreferrer">{source.publisher} · {source.model}</a>
      </li>)}</ul>
    </details>}
  </div>
}

function AiProductCard({ product, accessory, device, onAdd, onNavigate, cart, feedback }) {
  const inStock = product.stockQty > 0
  const available = inStock && product.canAddToCart === true
  const busy = cart.pendingIds.has(product.id)
  const detail = `/san-pham/${product.slug}`
  return <article className="nova-ai-product" data-product-id={product.id}>
    <div className="nova-ai-product-main">
      <div className="nova-ai-product-image" aria-hidden="true">
        <AiProductImage key={product.image} product={product}/>
      </div>
      <div className="nova-ai-product-info">
        <h4>{product.name}</h4>
        {device && <span className="nova-ai-for-device">Cho {device.name}</span>}
        <strong>{formatCurrency(product.price)}</strong>
        <span className={inStock ? 'stock-ok' : 'stock-out'}>{inStock ? `Còn ${product.stockQty} sản phẩm` : 'Tạm hết hàng'}</span>
      </div>
    </div>
    {accessory && <CompatibilityDetails accessory={accessory}/>}
    <div className="nova-ai-product-actions">
      <Link to={detail} state={{ productId: product.id }} onClick={onNavigate} aria-label={`Xem chi tiết ${product.name}`}>
        Xem chi tiết <ArrowUpRight size={14} aria-hidden="true"/>
      </Link>
      <button type="button" disabled={!available || busy || cart.authPending || cart.admin}
        onClick={() => onAdd(product)} aria-label={`Thêm ${product.name} vào giỏ`}>
        <ShoppingBag size={14} aria-hidden="true"/>
        {busy ? 'Đang thêm…' : 'Thêm vào giỏ'}
      </button>
    </div>
    {cart.admin && available && <small className="nova-ai-restriction">Giỏ hàng dành cho tài khoản khách hàng.</small>}
    {inStock && !available && <small className="nova-ai-restriction">Sản phẩm chưa thể thêm vào giỏ.</small>}
    {feedback && <div className={`nova-ai-feedback ${feedback.kind}`} role={feedback.kind === 'success' ? 'status' : 'alert'}>
      {feedback.kind === 'success' && <Check size={15} aria-hidden="true"/>}
      <span>{feedback.text}{feedback.kind === 'success' && <> <Link to="/gio-hang" onClick={onNavigate}>Xem giỏ hàng</Link></>}</span>
    </div>}
  </article>
}

function ComparisonTable({ comparison, index }) {
  const { columns, rows, notes, preferred } = comparison
  const criteria = new Set(comparison.criteria)
  return <section className="nova-ai-result-section">
    <h3 id={`nova-ai-comparison-${index}`}>So sánh sản phẩm</h3>
    <div className="nova-ai-table-scroll" tabIndex={0} role="region" aria-labelledby={`nova-ai-comparison-${index}`}>
      <table className="nova-ai-table">
        <thead><tr><th scope="col">Tiêu chí</th>{columns.map(({ id, name }) => <th scope="col" key={id}>{name}</th>)}</tr></thead>
        <tbody>{rows.map((row) => <tr key={row.key} className={criteria.has(row.key) ? 'is-priority' : undefined}>
          <th scope="row">{row.label}</th>
          {columns.map(({ id }) => {
            const value = row.values[id]
            let label = typeof value === 'number' || typeof value === 'string' ? value : 'Chưa có dữ liệu'
            if (row.key === 'price' && Number.isSafeInteger(value)) label = formatCurrency(value)
            if (row.key === 'stockQty' && Number.isSafeInteger(value)) label = value > 0 ? `Còn ${value}` : 'Tạm hết hàng'
            return <td key={id} className={value == null ? 'is-missing' : undefined}>{label}</td>
          })}
        </tr>)}</tbody>
      </table>
    </div>
    {(notes.length > 0 || preferred) && <div className="nova-ai-comparison-notes">
      {preferred && <strong>Gợi ý ưu tiên · {preferred.name}</strong>}
      {notes.length > 0 && <ul>{notes.map((note) => <li key={note}>{note}</li>)}</ul>}
    </div>}
  </section>
}

function comparisonFrom(value, products) {
  if (!Array.isArray(value?.productIds) || !Array.isArray(value.rows)) return null
  const columns = [...new Set(value.productIds)].map((id) => products.get(id))
  if (columns.length < 2 || columns.length > 4 || columns.some((column) => !column)) return null
  const rows = value.rows.filter((row) => typeof row?.key === 'string' && typeof row.label === 'string'
    && row.values && typeof row.values === 'object' && !Array.isArray(row.values))
  if (!rows.length) return null
  const notes = [...new Set(list(value.notes).filter((line) => typeof line === 'string' && line.trim()
    && !rows.some(({ label }) => line.startsWith(`${label} — `))))]
  const preferred = notes.length ? columns.find((column) => column.id === value.preferredProductId
    && column.canAddToCart && column.stockQty > 0 && notes.some((note) => note.includes(column.name))) : undefined
  return { columns, rows, notes, preferred, criteria: Array.isArray(value.criteria) ? value.criteria : [] }
}

export default function AiMessageDetails({ item, index, cart, onAdd, onNavigate }) {
  const products = new Map(item.status === 'answered'
    ? list(item.products).filter(isAiProduct).map((product) => [product.id, product]) : [])
  const comparison = comparisonFrom(item.comparison, products)
  const relations = list(item.accessories).filter(Boolean)
  const accessories = relations.filter((accessory) => availableCompatibility.includes(accessory.compatibilityStatus)
    && products.has(accessory.deviceProductId) && products.has(accessory.accessoryProductId)
    && (accessory.compatibilityStatus !== 'conditional' || list(accessory.conditions).some((condition) => typeof condition === 'string' && condition.trim())))
  const accessoryIds = new Set(relations.map((accessory) => accessory.accessoryProductId))
  const regularProducts = [...products.values()].filter(({ id }) => !accessoryIds.has(id))
  const checks = list(item.compatibilityChecks).filter((accessory) => accessory && Object.hasOwn(compatibilityLabels, accessory.compatibilityStatus))
  const replyLines = item.text.split(/\r?\n/).filter((line) => line.trim())
  const displayedLines = comparison || accessories.length ? replyLines.slice(0, 1)
    : replyLines.filter((line) => !checks.some((check) => line === check.reason))

  const card = (product, accessory) => <AiProductCard key={product.id} product={product} accessory={accessory}
    device={products.get(accessory?.deviceProductId)} cart={cart}
    feedback={cart.feedback[`${index}:${product.id}`]} onAdd={(item) => onAdd(item, index)} onNavigate={onNavigate}/>

  return <>
    {displayedLines.map((line, lineIndex) => <p key={lineIndex} className="nova-ai-copy">{line}</p>)}
    {comparison && <ComparisonTable comparison={comparison} index={index}/>}
    {accessories.length > 0 && <section className="nova-ai-result-section">
      <h3>Phụ kiện gợi ý</h3>
      <div className="nova-ai-card-list">{accessories.map((accessory) => card(products.get(accessory.accessoryProductId), accessory))}</div>
    </section>}
    {regularProducts.length > 0 && <section className="nova-ai-result-section">
      <h3>{accessories.length > 0 ? 'Thiết bị đang tư vấn' : 'Sản phẩm trong câu trả lời'}</h3>
      <div className="nova-ai-card-list">{regularProducts.map((product) => card(product))}</div>
    </section>}
    {checks.length > 0 && <section className="nova-ai-result-section nova-ai-checks">
      <h3>Kiểm tra tương thích</h3>
      {checks.map((check) => <CompatibilityDetails key={`${check.deviceProductId}-${check.accessoryProductId}`} accessory={check}/>)}
    </section>}
  </>
}
