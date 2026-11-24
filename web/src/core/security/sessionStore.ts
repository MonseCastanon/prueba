export interface StoredSession {
  readonly token: string
  readonly correo: string
  readonly rol: string
  readonly clienteId: number | null
  readonly nombre?: string | null
  readonly apellidoPaterno?: string | null
}

const SESSION_KEY = 'ecommerce_active_session'
const EXPIRED_REASON_KEY = 'ecommerce_expired_reason'

let memorySession: StoredSession | null = null
let memoryExpiredReason: string | null = null

function getStorage(): Storage | null {
  try {
    return typeof window !== 'undefined' && window.sessionStorage ? window.sessionStorage : null
  } catch {
    return null
  }
}

export const sessionStore = {
  getSession(): StoredSession | null {
    if (memorySession !== null) {
      return memorySession
    }
    const storage = getStorage()
    if (!storage) {
      return null
    }
    const raw = storage.getItem(SESSION_KEY)
    if (!raw) {
      return null
    }
    try {
      const parsed = JSON.parse(raw) as StoredSession
      if (typeof parsed.token === 'string' && typeof parsed.correo === 'string') {
        memorySession = parsed
        return parsed
      }
      return null
    } catch {
      return null
    }
  },

  getToken(): string | null {
    return this.getSession()?.token ?? null
  },

  setSession(session: StoredSession): void {
    memorySession = session
    memoryExpiredReason = null
    const storage = getStorage()
    if (storage) {
      storage.setItem(SESSION_KEY, JSON.stringify(session))
      storage.removeItem(EXPIRED_REASON_KEY)
    }
  },

  clearSession(expiredReason?: string): void {
    memorySession = null
    const storage = getStorage()
    if (storage) {
      storage.removeItem(SESSION_KEY)
    }
    if (expiredReason) {
      memoryExpiredReason = expiredReason
      if (storage) {
        storage.setItem(EXPIRED_REASON_KEY, expiredReason)
      }
    }
  },

  consumeExpiredReason(): string | null {
    const storage = getStorage()
    const reason = memoryExpiredReason ?? (storage ? storage.getItem(EXPIRED_REASON_KEY) : null)
    memoryExpiredReason = null
    if (storage) {
      storage.removeItem(EXPIRED_REASON_KEY)
    }
    return reason
  },
}
