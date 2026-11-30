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

export interface SessionProfileUpdate {
  readonly correo?: string
  readonly nombre?: string | null
  readonly apellidoPaterno?: string | null
}

export interface AuthContextValue {
  readonly session: StoredSession | null
  readonly isAuthenticated: boolean
  readonly revokedMessage: string | null
  readonly establishSession: (authResponse: AuthTokenResponse) => void
  readonly updateSessionProfile: (updates: SessionProfileUpdate) => void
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

  useEffect(() => {
    if (!session || (session.nombre && session.apellidoPaterno)) {
      return
    }
    let active = true
    void authService
      .fetchAuthenticatedProfile()
      .then((profile) => {
        if (!active || !profile?.nombre) {
          return
        }
        const enriched: StoredSession = {
          ...session,
          nombre: profile.nombre,
          apellidoPaterno: profile.apellidoPaterno,
        }
        sessionStore.setSession(enriched)
        setSession(enriched)
      })
      .catch(() => {
        // En pruebas o si el perfil no está disponible, conserva la sesión actual
      })
    return () => {
      active = false
    }
  }, [session])

  const establishSession = useCallback((authResponse: AuthTokenResponse) => {
    const next: StoredSession = {
      token: authResponse.token,
      correo: authResponse.correo,
      rol: authResponse.rol,
      clienteId: authResponse.clienteId,
      nombre: authResponse.nombre ?? null,
      apellidoPaterno: authResponse.apellidoPaterno ?? null,
    }
    sessionStore.setSession(next)
    setSession(next)
    setRevokedMessage(null)
  }, [])

  const updateSessionProfile = useCallback((updates: SessionProfileUpdate) => {
    setSession((prev) => {
      const base = prev ?? sessionStore.getSession()
      if (!base) {
        return null
      }
      const next: StoredSession = {
        ...base,
        correo: updates.correo?.trim() ? updates.correo.trim() : base.correo,
        nombre: updates.nombre !== undefined ? updates.nombre : base.nombre,
        apellidoPaterno:
          updates.apellidoPaterno !== undefined
            ? updates.apellidoPaterno
            : base.apellidoPaterno,
      }
      sessionStore.setSession(next)
      return next
    })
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
      updateSessionProfile,
      clearRevokedMessage,
      logout,
    }),
    [session, revokedMessage, establishSession, updateSessionProfile, clearRevokedMessage, logout],
  )

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}
