import axios, { type AxiosInstance } from 'axios'
import { loadEnvironment } from '../config/environment'
import { attachAuthInterceptors } from './authInterceptor'

export function createAxiosClient(): AxiosInstance {
  const env = loadEnvironment({
    VITE_API_BASE_URL: import.meta.env.VITE_API_BASE_URL as string | undefined,
    VITE_REQUEST_TIMEOUT_MS: import.meta.env.VITE_REQUEST_TIMEOUT_MS as string | undefined,
  })

  const instance = axios.create({
    baseURL: env.apiBaseUrl,
    timeout: env.requestTimeoutMs,
    headers: {
      'Content-Type': 'application/json',
    },
  })

  attachAuthInterceptors(instance)
  return instance
}

export const axiosClient: AxiosInstance = createAxiosClient()
