import { useEffect, useRef, useState } from 'react'
import { Bot, Maximize2, Minimize2, RotateCcw, Send, Sparkles, User, X } from 'lucide-react'
import AiMessageDetails, { isAiProduct } from './AiMessageDetails'
import { useCustomerCartAction } from '../hooks/useCustomerCartAction'
import { askNovaAssistant, isNovaDemo } from '../services/aiService'
import { useAuthStore } from '../store/useAuthStore'
import { useCartStore } from '../store/useCartStore'
import { formatCurrency } from '../utils/format'
import './novaAssistant.css'

const welcome = { role: 'assistant', text: 'Xin chào! Mình là Nova. Bạn muốn tìm thiết bị theo nhu cầu, so sánh sản phẩm hay chọn phụ kiện?' }
const replyLabels = {
  demo: 'Phản hồi demo',
  gemini: 'Gemini · Dữ liệu NovaMart',
  novamart: 'Thông tin từ NovaMart',
}
const suggestions = [
  ['So sánh laptop', 'So sánh APL-MBP14-M4P và ASU-ROG-G16.'],
  ['So sánh điện thoại', 'So sánh iPhone 16 Pro Max với Samsung Galaxy S25 Ultra.'],
  ['Tìm phụ kiện', 'Gợi ý chuột và bàn phím tương thích với MacBook.'],
  ['Theo ngân sách', 'Tư vấn laptop lập trình dưới 50 triệu đồng.'],
]

function conversationContext(messages) {
  const reset = messages.findLastIndex((item) => item.conversation?.reset)
  const scoped = messages.slice(Math.max(0, reset - 1))
  const recent = scoped.toReversed()
  const deviceProductId = recent.find((item) => item.conversation)?.conversation.deviceProductId ?? null
  const accessoryProductIds = recent.find((item) => item.accessories?.some((accessory) =>
    accessory.deviceProductId === deviceProductId))?.accessories.map((accessory) => accessory.accessoryProductId) ?? []
  return {
    recentUserMessages: scoped.filter((item) => item.role === 'user').slice(-3).map((item) => item.text),
    productIds: [...new Set(recent.flatMap((item) =>
      item.products?.filter(isAiProduct).map((product) => product.id) ?? []))].slice(0, 5),
    comparisonProductIds: recent.find((item) => item.comparison?.rows?.some((row) =>
      row.key === 'cpu' || row.key === 'chip'))?.comparison.productIds ?? [],
    accessoryProductIds,
    deviceProductId,
  }
}

function choicesFor(item) {
  if (!Array.isArray(item?.choices)) return []
  return item.choices.filter((group) => Array.isArray(group.items) && group.items.length
    && ['compare', 'choose', 'price', 'stock', 'compatibility'].includes(group.action)
    && group.items.every((entry) => /^[\p{L}\p{N}][\p{L}\p{N}._-]{0,63}$/u.test(entry.sku)
      && typeof entry.name === 'string' && Number.isSafeInteger(entry.price)))
}

const normalizeChoice = (text) => text.normalize('NFD').replace(/\p{Diacritic}/gu, '').toLowerCase().trim()

function identifyChoice(question, groups) {
  const options = groups.flatMap((group, index) => group.items.map((item) => ({ group: index, item })))
  const number = question.match(/^(?:mẫu |số |chọn (?:mẫu |số )?)?([1-9]\d?)\.?$/iu)
  if (number) return options[Number(number[1]) - 1]
  const text = normalizeChoice(question).replace(/^(?:toi |minh |em )?chon /, '').replace(/[.!?]$/, '')
  const matches = options.filter(({ item }) => [item.name, item.sku].some((name) => normalizeChoice(name) === text))
  return matches.length === 1 ? matches[0] : undefined
}

export default function ChatWidget() {
  const [open, setOpen] = useState(false)
  const [expanded, setExpanded] = useState(false)
  const [input, setInput] = useState('')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [messages, setMessages] = useState([welcome])
  const [feedback, setFeedback] = useState({})
  const [selectedChoices, setSelectedChoices] = useState({})
  const [pendingIds, setPendingIds] = useState(() => new Set())
  const authPending = useAuthStore((state) => state.pending)
  const admin = useAuthStore((state) => state.user?.role === 'ADMIN')
  const addItem = useCartStore((state) => state.addItem)
  const authorizeCart = useCustomerCartAction()

  const historyRef = useRef(null)
  const lastMessageRef = useRef(null)
  const inputRef = useRef(null)
  const launcherRef = useRef(null)
  const requestRef = useRef(null)
  const addingRef = useRef(new Set())

  useEffect(() => {
    const openChat = () => setOpen(true)
    window.addEventListener('novamart:open-chat', openChat)
    return () => {
      window.removeEventListener('novamart:open-chat', openChat)
      requestRef.current?.abort()
    }
  }, [])

  useEffect(() => {
    if (open) inputRef.current?.focus({ preventScroll: true })
  }, [open])

  useEffect(() => {
    const history = historyRef.current
    if (!history) return
    if (!busy && !error && messages.at(-1)?.role === 'assistant') {
      history.scrollTop = Math.max(0, (lastMessageRef.current?.offsetTop ?? 0) - 12)
    } else {
      history.scrollTop = history.scrollHeight
    }
  }, [messages, busy, error, open])

  const close = () => {
    setOpen(false)
    requestAnimationFrame(() => launcherRef.current?.focus({ preventScroll: true }))
  }

  const send = async (value = input) => {
    const message = value.trim()
    if (!message || requestRef.current) return
    const request = new AbortController()
    requestRef.current = request
    setMessages((items) => [...items, { role: 'user', text: message }])
    setInput('')
    setError('')
    setBusy(true)
    try {
      const result = await askNovaAssistant(message, { signal: request.signal, context: conversationContext(messages) })
      if (!request.signal.aborted) {
        setMessages((items) => [...items, { ...result, role: 'assistant', text: result.reply }])
        setSelectedChoices({})
      }
    } catch (failure) {
      if (!request.signal.aborted) {
        const retryAfter = failure?.retryAfter
        const detail = failure instanceof Error ? failure.message : 'Không nhận được phản hồi từ trợ lý.'
        setError(/^\d+$/.test(retryAfter ?? '') ? `${detail} Thử lại sau ${retryAfter} giây.` : detail)
        setMessages((items) => items.slice(0, -1))
        setInput((draft) => draft || message)
      }
    } finally {
      requestRef.current = null
      if (!request.signal.aborted) setBusy(false)
    }
  }

  const activeChoices = choicesFor(messages.at(-1))
  const selectChoice = (group, item) => {
    const chosen = { ...selectedChoices, [group]: item }
    const ready = activeChoices.map((entry, index) => chosen[index] ?? (entry.items.length === 1 ? entry.items[0] : null))
    if (ready.some((entry) => !entry)) {
      setSelectedChoices(chosen)
      setInput('')
      return
    }
    const sku = ready[0].sku
    const message = {
      compare: () => 'So sánh ' + ready.map((entry) => entry.sku).join(' và ') + '.',
      compatibility: () => 'Gợi ý phụ kiện tương thích với ' + sku + '.',
      price: () => sku + ' giá bao nhiêu?',
      stock: () => sku + ' còn hàng không?',
      choose: () => 'Tôi chọn ' + sku + '.',
    }[activeChoices[group].action]()
    void send(message)
  }

  const submit = () => {
    const choice = identifyChoice(input.trim(), activeChoices)
    if (choice) selectChoice(choice.group, choice.item)
    else void send()
  }

  const addProduct = async (product, index) => {
    if (isNovaDemo || !isAiProduct(product) || product.canAddToCart !== true || product.stockQty <= 0
      || addingRef.current.has(product.id)) return
    const { user, pending, accessToken } = useAuthStore.getState()
    if (!authorizeCart()) {
      if (!user && !pending) setOpen(false)
      return
    }

    const key = `${index}:${product.id}`
    addingRef.current.add(product.id)
    setPendingIds(new Set(addingRef.current))
    setFeedback((current) => ({ ...current, [key]: null }))
    try {
      const added = await addItem(product, 1)
      const auth = useAuthStore.getState()
      const cart = useCartStore.getState()
      const line = added && auth.accessToken === accessToken
        ? cart.items.find((item) => String(item.id) === product.id) : null
      if (!line) {
        const detail = auth.accessToken !== accessToken ? auth.notice || 'Vui lòng đăng nhập lại để thêm sản phẩm.'
          : cart.error || 'Chưa thể thêm sản phẩm. Bạn có thể thử lại.'
        setFeedback((current) => ({ ...current, [key]: { kind: 'error', text: detail } }))
        return
      }
      const priceChange = line.price !== product.price ? ` Giá hiện tại trong giỏ là ${formatCurrency(line.price)}.` : ''
      setFeedback((current) => ({ ...current, [key]: { kind: 'success', text: `Đã thêm 1 sản phẩm vào giỏ.${priceChange}` } }))
    } catch {
      setFeedback((current) => ({ ...current, [key]: { kind: 'error', text: 'Chưa thể thêm sản phẩm. Bạn có thể thử lại.' } }))
    } finally {
      addingRef.current.delete(product.id)
      setPendingIds(new Set(addingRef.current))
    }
  }

  const reset = () => {
    setMessages([welcome])
    setInput('')
    setError('')
    setFeedback({})
    setSelectedChoices({})
    inputRef.current?.focus({ preventScroll: true })
  }

  const cart = { pendingIds, authPending, admin, feedback }
  return <>
    {open && <section id="nova-chat-panel" className={`chat-panel nova-assistant${expanded ? ' is-expanded' : ''}`}
      aria-labelledby="nova-assistant-title" onKeyDown={(event) => { if (event.key === 'Escape') close() }}>
      <div className="chat-head">
        <div className="chat-avatar"><Bot size={21} aria-hidden="true"/></div>
        <div className="nova-assistant-heading">
          <h2 id="nova-assistant-title">Nova Assistant</h2>
          <span>{isNovaDemo ? 'Chế độ demo' : 'Trợ lý mua sắm thông minh'}</span>
        </div>
        <button className="nova-expand-chat" type="button" onClick={() => setExpanded((value) => !value)}
          aria-label={expanded ? 'Thu nhỏ chat' : 'Mở rộng chat'} aria-pressed={expanded}
          title={expanded ? 'Thu nhỏ' : 'Mở rộng'}>
          {expanded ? <Minimize2 size={17} aria-hidden="true"/> : <Maximize2 size={17} aria-hidden="true"/>}
        </button>
        <button type="button" onClick={reset} disabled={busy || pendingIds.size > 0} aria-label="Làm mới hội thoại" title="Làm mới">
          <RotateCcw size={17} aria-hidden="true"/>
        </button>
        <button type="button" onClick={close} aria-label="Đóng chat" title="Đóng"><X size={20} aria-hidden="true"/></button>
      </div>
      <div className="chat-messages" ref={historyRef} role="log" aria-label="Lịch sử hội thoại">
        {messages.map((item, index) => <div className={`chat-message ${item.role}`} key={index}
          ref={index === messages.length - 1 ? lastMessageRef : undefined}>
          <span className="chat-message-icon" aria-hidden="true">{item.role === 'assistant' ? <Bot size={16}/> : <User size={15}/>}</span>
          <div className="nova-ai-bubble">
            {item.provider && <span className="nova-ai-provider">{replyLabels[item.provider]}</span>}
            {item.role === 'assistant' ? <AiMessageDetails item={item} index={index} cart={cart}
              onAdd={addProduct} onNavigate={() => setOpen(false)}/> : <p className="nova-ai-copy">{item.text}</p>}
            {index === messages.length - 1 && activeChoices.length > 0 &&
              <div className="nova-ai-choices" aria-label="Chọn mẫu sản phẩm">
                {activeChoices.map((group, groupIndex) => <fieldset key={groupIndex}>
                  <legend>{group.label}</legend>
                  {group.items.map((option, optionIndex) => {
                    const ordinal = activeChoices.slice(0, groupIndex).reduce((n, earlier) => n + earlier.items.length, 0) + optionIndex + 1
                    return <button key={option.id} type="button" disabled={busy}
                      aria-pressed={selectedChoices[groupIndex]?.id === option.id}
                      onClick={() => selectChoice(groupIndex, option)}>
                      <strong>{ordinal}. {option.name}</strong>
                      <span>{formatCurrency(option.price)} · {option.stockQty > 0 ? 'Còn hàng' : 'Tạm hết hàng'}</span>
                      {option.facts?.length > 0 && <small>{option.facts.join(' · ')}</small>}
                    </button>
                  })}
                </fieldset>)}
              </div>}
          </div>
        </div>)}
        {busy && <div className="chat-typing" role="status"><span className="nova-ai-spinner" aria-hidden="true"/>Nova đang tìm câu trả lời…</div>}
        {error && <div className="chat-typing nova-ai-query-error" role="alert">{error}</div>}
      </div>
      {!isNovaDemo && <div className="chat-suggestions" aria-label="Gợi ý câu hỏi">
        {suggestions.map(([label, question]) => <button type="button" key={label} disabled={busy} onClick={() => send(question)}>
          {label}
        </button>)}
      </div>}
      <form className="chat-input" onSubmit={(event) => { event.preventDefault(); submit() }}>
        <input ref={inputRef} value={input} maxLength={2000} onChange={(event) => setInput(event.target.value)}
          placeholder="Nhập nhu cầu của bạn…" aria-label="Câu hỏi cho Nova"/>
        <button type="submit" disabled={!input.trim() || busy} aria-label={error ? 'Gửi lại' : 'Gửi'} title={error ? 'Gửi lại' : 'Gửi'}>
          <Send size={18} aria-hidden="true"/>
        </button>
      </form>
    </section>}
    <button ref={launcherRef} type="button" className={`chat-fab nova-ai-launcher${open ? ' is-open' : ''}`}
      onClick={() => open ? close() : setOpen(true)}
      aria-label={open ? 'Đóng trợ lý AI' : 'Mở trợ lý AI'} aria-expanded={open} aria-controls={open ? 'nova-chat-panel' : undefined}>
      {open ? <X size={23} aria-hidden="true"/> : <><Sparkles size={19} aria-hidden="true"/><span>Hỏi Nova</span></>}
    </button>
  </>
}
