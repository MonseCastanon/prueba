import { useCallback, useState } from 'react'
import { classifyError } from '../../../core/api/errorClassifier'
import { authService } from '../services/authService'
import type {
  ClienteRegistradoResponse,
  ClienteRegistroPayload,
} from '../types/authTypes'

export interface UseRegistrationReturn {
  readonly loading: boolean
  readonly error: string | null
  readonly registeredClient: ClienteRegistradoResponse | null
  readonly submitRegistration: (payload: ClienteRegistroPayload) => Promise<boolean>
  readonly resetRegistration: () => void
}

export function useRegistration(): UseRegistrationReturn {
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [registeredClient, setRegisteredClient] =
    useState<ClienteRegistradoResponse | null>(null)

  const submitRegistration = useCallback(
    async (payload: ClienteRegistroPayload): Promise<boolean> => {
      setLoading(true)
      setError(null)
      try {
        const response = await authService.registerClient(payload)
        setRegisteredClient(response.datos)
        return true
      } catch (err: unknown) {
        const classified = classifyError(err)
        setError(classified.message)
        return false
      } finally {
        setLoading(false)
      }
    },
    [],
  )

  const resetRegistration = useCallback(() => {
    setError(null)
    setRegisteredClient(null)
  }, [])

  return {
    loading,
    error,
    registeredClient,
    submitRegistration,
    resetRegistration,
  }
}
