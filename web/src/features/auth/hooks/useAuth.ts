import { useCallback, useContext, useState } from 'react'
import { classifyError } from '../../../core/api/errorClassifier'
import { AuthContext, type AuthContextValue } from '../context/AuthContext'
import { authService } from '../services/authService'
import type { LoginCredentials, SesionConflictoResponse } from '../types/authTypes'

export interface UseAuthReturn extends AuthContextValue {
  readonly loading: boolean
  readonly error: string | null
  readonly preAuthToken: string | null
  readonly conflictInfo: SesionConflictoResponse | null
  readonly submitLogin: (correo: string, password: string) => Promise<boolean>
  readonly confirmForceCloseSession: () => Promise<boolean>
  readonly cancelConflict: () => void
  readonly submitOtp: (codigo: string) => Promise<boolean>
  readonly requestOtpResend: () => Promise<boolean>
  readonly cancelOtpFlow: () => void
}

export function useAuth(): UseAuthReturn {
  const context = useContext(AuthContext)
  if (!context) {
    throw new Error('useAuth debe utilizarse dentro de un AuthProvider')
  }

  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [preAuthToken, setPreAuthToken] = useState<string | null>(null)
  const [conflictInfo, setConflictInfo] = useState<SesionConflictoResponse | null>(null)
  const [pendingCredentials, setPendingCredentials] = useState<LoginCredentials | null>(null)

  const submitLogin = useCallback(
    async (correo: string, password: string): Promise<boolean> => {
      setLoading(true)
      setError(null)
      setConflictInfo(null)
      context.clearRevokedMessage()

      const credentials: LoginCredentials = {
        correo: correo.trim(),
        password,
        plataforma: 'WEB',
      }

      try {
        const response = await authService.login(credentials)
        setPreAuthToken(response.preAuthToken)
        setPendingCredentials(null)
        return true
      } catch (err: unknown) {
        const classified = classifyError(err)
        if (classified.kind === 'SESSION_CONFLICT' && classified.conflictData) {
          setPendingCredentials(credentials)
          setConflictInfo(classified.conflictData)
          return false
        }
        setError(classified.message)
        return false
      } finally {
        setLoading(false)
      }
    },
    [context],
  )

  const confirmForceCloseSession = useCallback(async (): Promise<boolean> => {
    if (!pendingCredentials) {
      return false
    }
    setLoading(true)
    setError(null)
    try {
      const response = await authService.forceCloseAndLogin(pendingCredentials)
      setConflictInfo(null)
      setPendingCredentials(null)
      setPreAuthToken(response.preAuthToken)
      return true
    } catch (err: unknown) {
      const classified = classifyError(err)
      setError(classified.message)
      return false
    } finally {
      setLoading(false)
    }
  }, [pendingCredentials])

  const cancelConflict = useCallback(() => {
    setConflictInfo(null)
    setPendingCredentials(null)
  }, [])

  const submitOtp = useCallback(
    async (codigo: string): Promise<boolean> => {
      if (!preAuthToken) {
        return false
      }
      setLoading(true)
      setError(null)
      try {
        const authResponse = await authService.verifyOtp({
          preAuthToken,
          codigo: codigo.trim(),
        })
        context.establishSession(authResponse)
        setPreAuthToken(null)
        return true
      } catch (err: unknown) {
        const classified = classifyError(err)
        setError(classified.message)
        return false
      } finally {
        setLoading(false)
      }
    },
    [preAuthToken, context],
  )

  const requestOtpResend = useCallback(async (): Promise<boolean> => {
    if (!preAuthToken) {
      return false
    }
    setLoading(true)
    setError(null)
    try {
      await authService.resendOtp({ preAuthToken })
      return true
    } catch (err: unknown) {
      const classified = classifyError(err)
      if (classified.status === 401) {
        setPreAuthToken(null)
        setError('La sesión de verificación expiró. Inicie sesión nuevamente para recibir un código nuevo.')
        return false
      }
      setError(classified.message)
      return false
    } finally {
      setLoading(false)
    }
  }, [preAuthToken])

  const cancelOtpFlow = useCallback(() => {
    setPreAuthToken(null)
    setError(null)
  }, [])

  return {
    ...context,
    loading,
    error,
    preAuthToken,
    conflictInfo,
    submitLogin,
    confirmForceCloseSession,
    cancelConflict,
    submitOtp,
    requestOtpResend,
    cancelOtpFlow,
  }
}
