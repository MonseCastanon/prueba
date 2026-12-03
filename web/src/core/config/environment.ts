export interface Environment {
  readonly apiBaseUrl: string
  readonly requestTimeoutMs: number
}

export interface RawEnvironment {
  readonly VITE_API_BASE_URL?: string
  readonly VITE_REQUEST_TIMEOUT_MS?: string
}

const DEFAULT_API_BASE_URL = 'http://localhost:8080'
const DEFAULT_TIMEOUT_MS = 30000

function parseTimeout(raw: string | undefined): number {
  if (raw === undefined || raw.trim() === '') {
    return DEFAULT_TIMEOUT_MS
  }
  const parsed = Number(raw)
  if (!Number.isInteger(parsed) || parsed <= 0) {
    throw new Error('VITE_REQUEST_TIMEOUT_MS debe ser un entero positivo')
  }
  return parsed
}

function parseBaseUrl(raw: string | undefined): string {
  const value = raw === undefined || raw.trim() === '' ? DEFAULT_API_BASE_URL : raw.trim()
  let url: URL
  try {
    url = new URL(value)
  } catch {
    throw new Error('VITE_API_BASE_URL no es una URL valida')
  }
  if (url.protocol !== 'http:' && url.protocol !== 'https:') {
    throw new Error('VITE_API_BASE_URL debe usar http o https')
  }
  return value.replace(/\/+$/, '')
}

export function loadEnvironment(raw: RawEnvironment): Environment {
  return {
    apiBaseUrl: parseBaseUrl(raw.VITE_API_BASE_URL),
    requestTimeoutMs: parseTimeout(raw.VITE_REQUEST_TIMEOUT_MS),
  }
}
