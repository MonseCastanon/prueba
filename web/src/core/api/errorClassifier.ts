import axios from 'axios'

export type ErrorKind =
  | 'TIMEOUT_OR_NETWORK'
  | 'SESSION_REVOKED'
  | 'UNAUTHORIZED'
  | 'FORBIDDEN'
  | 'SESSION_CONFLICT'
  | 'RATE_LIMIT'
  | 'UNPROCESSABLE'
  | 'BAD_REQUEST'
  | 'NOT_FOUND'
  | 'SERVER_ERROR'

export interface ClassifiedError {
  readonly kind: ErrorKind
  readonly status: number | null
  readonly message: string
  readonly code?: string
  readonly conflictData?: {
    readonly plataforma: 'WEB' | 'MOBILE'
    readonly fecha: string
    readonly mensaje: string
  }
}

interface BackendErrorBody {
  readonly mensaje?: string
  readonly plataforma?: 'WEB' | 'MOBILE'
  readonly fecha?: string
  readonly detalles?: {
    readonly codigo?: string
  }
}

export function classifyError(error: unknown): ClassifiedError {
  if (!axios.isAxiosError(error)) {
    const fallbackMessage = error instanceof Error ? error.message : 'Error inesperado'
    return {
      kind: 'SERVER_ERROR',
      status: null,
      message: fallbackMessage,
    }
  }

  if (error.code === 'ECONNABORTED' || error.code === 'ERR_NETWORK' || !error.response) {
    return {
      kind: 'TIMEOUT_OR_NETWORK',
      status: null,
      message: 'Tiempo de espera agotado o fallo de conexión con el servidor.',
      code: error.code,
    }
  }

  const status = error.response.status
  const data = (error.response.data ?? {}) as BackendErrorBody
  const message = typeof data.mensaje === 'string' && data.mensaje.trim() !== ''
    ? data.mensaje
    : 'Error en la comunicación con el servidor'
  const detailCode = data.detalles?.codigo

  if (status === 401) {
    if (message === 'SESION_REVOCADA_O_EXPIRADA') {
      return {
        kind: 'SESSION_REVOKED',
        status: 401,
        message: 'Su sesión fue cerrada desde otro dispositivo o ha expirado.',
        code: 'SESION_REVOCADA_O_EXPIRADA',
      }
    }
    return {
      kind: 'UNAUTHORIZED',
      status: 401,
      message,
      code: detailCode,
    }
  }

  if (status === 403) {
    return {
      kind: 'FORBIDDEN',
      status: 403,
      message: 'No posee los privilegios requeridos para esta operación.',
    }
  }

  if (status === 409 && data.plataforma) {
    return {
      kind: 'SESSION_CONFLICT',
      status: 409,
      message,
      conflictData: {
        plataforma: data.plataforma,
        fecha: data.fecha ?? '',
        mensaje: message,
      },
    }
  }

  if (status === 429) {
    return {
      kind: 'RATE_LIMIT',
      status: 429,
      message,
      code: detailCode,
    }
  }

  if (status === 422) {
    return {
      kind: 'UNPROCESSABLE',
      status: 422,
      message,
      code: detailCode,
    }
  }

  if (status === 400) {
    return {
      kind: 'BAD_REQUEST',
      status: 400,
      message,
      code: detailCode,
    }
  }

  if (status === 404) {
    return {
      kind: 'NOT_FOUND',
      status: 404,
      message,
    }
  }

  return {
    kind: 'SERVER_ERROR',
    status,
    message,
    code: detailCode,
  }
}
