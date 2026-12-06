import { create } from 'zustand'

const sessionKey = 'novamart-auth-v1'
const expiredMessage = 'Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.'

function restore() {
  try {
    const session = JSON.parse(sessionStorage.getItem(sessionKey))
    if (typeof session?.accessToken === 'string' && Date.parse(session.expiresAt) > Date.now()) {
      return { accessToken: session.accessToken, expiresAt: session.expiresAt, pending: true }
    }
    if (session) {
      sessionStorage.removeItem(sessionKey)
      return { notice: expiredMessage }
    }
  } catch {
    // Authentication still works in memory if session storage is unavailable.
  }
  return {}
}

export const useAuthStore = create((set, get) => ({
  accessToken: null,
  expiresAt: null,
  user: null,
  pending: false,
  notice: '',
  ...restore(),
  start: ({ accessToken, expiresAt, user }) => {
    try { sessionStorage.setItem(sessionKey, JSON.stringify({ accessToken, expiresAt })) } catch { /* In-memory session. */ }
    set({ accessToken, expiresAt, user, pending: false, notice: '' })
  },
  finishRestore: (accessToken, user) => {
    if (get().accessToken === accessToken) set({ user, pending: false })
  },
  end: (expired = false, expectedToken = get().accessToken) => {
    if (get().accessToken !== expectedToken) return
    try { sessionStorage.removeItem(sessionKey) } catch { /* In-memory session. */ }
    set({ accessToken: null, expiresAt: null, user: null, pending: false, notice: expired ? expiredMessage : '' })
  },
}))
