import {
  createContext,
  useCallback,
  useEffect,
  useMemo,
  useState,
  type ReactNode,
} from 'react'
import { setUnauthorizedHandler } from '../../../core/api/authInterceptor'
import { sessionStore, type StoredSession } from '../../../core/security/sessionStore'
import { authService } from '../services/authService'
import type { AuthTokenResponse } from '../types/authTypes'

export interface AuthContextValue {
  readonly session: StoredSession | null
  readonly isAuthenticated: boolean
  readonly revokedMessage: string | null
  readonly establishSession: (authResponse: AuthTokenResponse) => void
  readonly clearRevokedMessage: () => void
  readonly logout: () => Promise<void>
}

export const AuthContext = createContext<AuthContextValue | null>(null)

interface AuthProviderProps {
  readonly children: ReactNode
}

export function AuthProvider({ children }: AuthProviderProps) {
  const [session, setSession] = useState<StoredSession | null>(() => sessionStore.getSession())
  const [revokedMessage, setRevokedMessage] = useState<string | null>(() =>
    sessionStore.consumeExpiredReason(),
  )

  useEffect(() => {
    setUnauthorizedHandler((reason: string) => {
      setSession(null)
      setRevokedMessage(reason)
    })
    return () => {
      setUnauthorizedHandler(null)
    }
  }, [])

  const establishSession = useCallback((authResponse: AuthTokenResponse) => {
    const next: StoredSession = {
      token: authResponse.token,
      correo: authResponse.correo,
      rol: authResponse.rol,
      clienteId: authResponse.clienteId,
    }
    sessionStore.setSession(next)
    setSession(next)
    setRevokedMessage(null)
  }, [])

  const clearRevokedMessage = useCallback(() => {
    setRevokedMessage(null)
  }, [])

  const logout = useCallback(async () => {
    try {
      await authService.logout()
    } catch {
      // Si el token ya estaba revocado en servidor, igual limpiamos la sesión local
    } finally {
      sessionStore.clearSession()
      setSession(null)
    }
  }, [])

  const value = useMemo<AuthContextValue>(
    () => ({
      session,
      isAuthenticated: session !== null,
      revokedMessage,
      establishSession,
      clearRevokedMessage,
      logout,
    }),
    [session, revokedMessage, establishSession, clearRevokedMessage, logout],
  )

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}
