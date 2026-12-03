import type { AxiosInstance, InternalAxiosRequestConfig } from 'axios'
import { classifyError } from './errorClassifier'
import { sessionStore } from '../security/sessionStore'

export type UnauthorizedHandler = (reason: string) => void

let onUnauthorizedCallback: UnauthorizedHandler | null = null

export function setUnauthorizedHandler(handler: UnauthorizedHandler | null): void {
  onUnauthorizedCallback = handler
}

export function attachAuthInterceptors(client: AxiosInstance): void {
  client.interceptors.request.use((config: InternalAxiosRequestConfig) => {
    const token = sessionStore.getToken()
    if (token && !config.headers.get('Authorization')) {
      config.headers.set('Authorization', `Bearer ${token}`)
    }
    return config
  })

  client.interceptors.response.use(
    (response) => response,
    (error: unknown) => {
      const classified = classifyError(error)
      if (classified.kind === 'SESSION_REVOKED') {
        sessionStore.clearSession(classified.message)
        if (onUnauthorizedCallback) {
          onUnauthorizedCallback(classified.message)
        }
      }
      return Promise.reject(error)
    },
  )
}
